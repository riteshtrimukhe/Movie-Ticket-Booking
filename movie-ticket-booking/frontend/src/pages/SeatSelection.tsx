import { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useSeats } from '../hooks/useSeats';
import { useBookSeats } from '../hooks/useBookSeats';
import { useShowtimeDetails } from '../hooks/useShowtimes';
import { useAuth } from '../context/AuthContext';
import client from '../api/client';

export default function SeatSelection() {
  const { showtimeId } = useParams<{ showtimeId: string }>();
  const parsedShowtimeId = showtimeId ? parseInt(showtimeId, 10) : undefined;

  const { data: seats, isLoading: isLoadingSeats, isError, error, refetch } = useSeats(parsedShowtimeId);
  const { data: showtime, isLoading: isLoadingShowtime } = useShowtimeDetails(parsedShowtimeId);
  const bookMutation = useBookSeats();
  const { user } = useAuth();

  const [selectedSeats, setSelectedSeats] = useState<number[]>([]);
  const [reservingSeats, setReservingSeats] = useState<Set<number>>(new Set());
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [verifying, setVerifying] = useState(false);

  // Subscribe to real-time seat updates via SSE
  useEffect(() => {
    if (!parsedShowtimeId) return;

    const eventSource = new EventSource(`/api/seats/stream/${parsedShowtimeId}`);

    eventSource.addEventListener('seat-update', (event) => {
      try {
        const data = JSON.parse(event.data);
        const { seatIds, status } = data as { seatIds: number[]; status: string };

        setReservingSeats(prev => {
          const next = new Set(prev);
          seatIds.forEach((id: number) => {
            if (status === 'RESERVED') next.add(id);
            else if (status === 'AVAILABLE') next.delete(id);
          });
          return next;
        });

        // When seats are released, also sync with DB
        if (status === 'AVAILABLE') refetch();
      } catch (e) {
        console.error('SSE parse error', e);
      }
    });

    return () => eventSource.close();
  }, [parsedShowtimeId]);

  // Load Razorpay Script dynamically on component mount
  useEffect(() => {
    const script = document.createElement('script');
    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
    script.async = true;
    document.body.appendChild(script);
    return () => {
      document.body.removeChild(script);
    };
  }, []);

  if (isLoadingSeats || isLoadingShowtime) {
    return (
      <div className="glass-card" style={{ textAlign: 'center', padding: '4rem' }}>
        <h2 className="page-title">Loading Seating Map...</h2>
        <p className="page-subtitle">Fetching real-time seat availability.</p>
      </div>
    );
  }

  if (isError) {
    return (
      <div className="glass-card alert-error">
        <h3>Failed to load seats</h3>
        <p>{error instanceof Error ? error.message : 'An error occurred.'}</p>
      </div>
    );
  }

  // Sort seats to ensure proper grid order (A1 to E10)
  const sortedSeats = seats ? [...seats].sort((a, b) => {
    const aRow = a.seatNumber.charAt(0);
    const aCol = parseInt(a.seatNumber.substring(1), 10);
    const bRow = b.seatNumber.charAt(0);
    const bCol = parseInt(b.seatNumber.substring(1), 10);

    if (aRow !== bRow) return aRow.localeCompare(bRow);
    return aCol - bCol;
  }) : [];

  const handleSeatClick = (seatId: number, available: boolean) => {
    if (!available) return;
    if (reservingSeats.has(seatId)) return; // being reserved by someone else right now

    // Reset messages on new selection
    setSuccessMessage(null);
    setErrorMessage(null);
    bookMutation.reset();

    setSelectedSeats((prev) => {
      if (prev.includes(seatId)) {
        return prev.filter((id) => id !== seatId);
      } else {
        return [...prev, seatId];
      }
    });
  };

  const handleBooking = async () => {
    if (selectedSeats.length === 0 || !parsedShowtimeId) return;

    setErrorMessage(null);
    setSuccessMessage(null);

    bookMutation.mutate(
      {
        showtimeId: parsedShowtimeId,
        seatIds: selectedSeats,
        userId: user?.username || 'user',
      },
      {
        onSuccess: (data) => {
          // Open Razorpay Checkout Modal
          const options = {
            key: data.keyId,
            amount: data.amount,
            currency: data.currency,
            name: 'CineWave',
            description: 'Movie Ticket Booking',
            order_id: data.razorpayOrderId,
            handler: async function (response: any) {
              setVerifying(true);
              setSuccessMessage("Payment received. Verifying payment signature...");
              try {
                const verifyRes = await client.post('/bookings/verify', {
                  bookingId: data.bookingId,
                  razorpayOrderId: response.razorpay_order_id,
                  razorpayPaymentId: response.razorpay_payment_id,
                  razorpaySignature: response.razorpay_signature
                });
                
                if (verifyRes.data.status === 'SUCCESS') {
                  setSuccessMessage(`Success! Booking ID: ${verifyRes.data.bookingId} confirmed. Confirmation email dispatched.`);
                  setSelectedSeats([]);
                  refetch(); // Reload seating map
                } else {
                  setErrorMessage(verifyRes.data.message || 'Payment verification failed');
                  setSuccessMessage(null);
                }
              } catch (err: any) {
                setErrorMessage(err.message || 'Payment verification request failed');
                setSuccessMessage(null);
              } finally {
                setVerifying(false);
              }
            },
            prefill: {
              name: user?.username || '',
              email: user?.email || '',
            },
            theme: {
              color: '#5850ec', // match --primary color
            },
            modal: {
                ondismiss: async function () {
                  setSuccessMessage(null);
                  setErrorMessage("Checkout cancelled. Releasing your reserved seats...");
                  try {
                    // Immediately release the seats on the backend
                    await client.post(`/bookings/${data.bookingId}/cancel`);
                  } catch (err) {
                    console.warn('Failed to cancel booking on server, seats will be auto-released in 5 minutes:', err);
                  } finally {
                    setErrorMessage("Checkout cancelled. Seats are now available again.");
                    setSelectedSeats([]);
                    refetch(); // Reload seating map with updated seat availability
                  }
                }
              }
          };

          const rzp = new (window as any).Razorpay(options);
          rzp.open();
        },
        onError: (err: any) => {
          setErrorMessage(err.message || 'Failed to initiate booking reservation');
        }
      }
    );
  };

  const selectedSeatNumbers = sortedSeats
    .filter((s) => selectedSeats.includes(s.id))
    .map((s) => s.seatNumber)
    .join(', ');

  const totalAmount = selectedSeats.length * (showtime?.price || 0);

  return (
    <div>
      <Link to="/movies" className="back-link">
        &larr; Cancel & Exit
      </Link>

      <h1 className="page-title">Select Seats</h1>
      {showtime ? (
        <p className="page-subtitle" style={{ marginBottom: '2rem', display: 'flex', gap: '1.5rem', justifyContent: 'center', flexWrap: 'wrap', fontSize: '1.05rem', opacity: 0.9 }}>
          <span>🎬 <strong>{showtime.movieTitle}</strong></span>
          <span>🏛️ <strong>{showtime.hall}</strong></span>
          <span>📍 <strong>{showtime.address}, {showtime.location}</strong></span>
          <span>📅 <strong>{new Date(showtime.showtime).toLocaleString('en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}</strong></span>
          <span>💰 <strong>₹{showtime.price.toFixed(2)} / seat</strong></span>
        </p>
      ) : (
        <p className="page-subtitle">Choose your preferred seating arrangement.</p>
      )}

      {/* Success Notification */}
      {successMessage && (
        <div className="alert-box alert-success" style={{ maxWidth: '100%', marginBottom: '2rem' }}>
          <span>{successMessage}</span>
          <button className="btn btn-secondary" style={{ padding: '0.25rem 0.5rem', fontSize: '0.8rem' }} onClick={() => setSuccessMessage(null)}>Dismiss</button>
        </div>
      )}

      {/* Error Notification */}
      {errorMessage && (
        <div className="alert-box alert-error" style={{ maxWidth: '100%', marginBottom: '2rem' }}>
          <span>Error: {errorMessage}</span>
          <button className="btn btn-secondary" style={{ padding: '0.25rem 0.5rem', fontSize: '0.8rem', color: '#ff8888' }} onClick={() => setErrorMessage(null)}>Dismiss</button>
        </div>
      )}

      <div className="glass-card seats-map-container">
        <div className="screen"></div>

        <div className="seats-grid">
          {sortedSeats.map((seat) => {
            const isSelected = selectedSeats.includes(seat.id);
            const isAvailable = seat.available;
            const isReservingByOther = reservingSeats.has(seat.id) && !isSelected;

            // Priority: reserving (amber) > booked (dark) > selected (purple) > available
            let seatClass = 'seat available';
            if (isReservingByOther) seatClass = 'seat reserving';
            else if (!isAvailable) seatClass = 'seat unavailable';
            else if (isSelected) seatClass = 'seat selected';

            return (
              <div
                key={seat.id}
                className={seatClass}
                onClick={() => handleSeatClick(seat.id, isAvailable)}
                title={`Seat ${seat.seatNumber} - ${isReservingByOther ? 'Being reserved' : isAvailable ? 'Available' : 'Booked'}`}
              >
                {seat.seatNumber}
              </div>
            );
          })}
        </div>

          <div className="seats-legend">
            <div className="legend-item">
              <div className="legend-box available"></div>
              <span>Available</span>
            </div>
            <div className="legend-item">
              <div className="legend-box selected"></div>
              <span>Selected</span>
            </div>
            <div className="legend-item">
              <div className="legend-box reserving"></div>
              <span>Being Reserved</span>
            </div>
            <div className="legend-item">
              <div className="legend-box unavailable"></div>
              <span>Booked</span>
            </div>
          </div>

        {/* Selection Summary and booking action */}
        <div className="summary-selection" style={{ maxWidth: '100%' }}>
          <div className="summary-text">
            <h3>Selected Seats ({selectedSeats.length})</h3>
            <p>{selectedSeatNumbers || 'None'}</p>
            {selectedSeats.length > 0 && (
              <p style={{ marginTop: '0.25rem', color: 'var(--primary)', fontWeight: 700 }}>
                Total Amount: ₹{totalAmount} INR
              </p>
            )}
          </div>
          <button
            className="btn btn-primary"
            disabled={selectedSeats.length === 0 || bookMutation.isPending || verifying}
            onClick={handleBooking}
          >
            {bookMutation.isPending ? 'Reserving...' : verifying ? 'Verifying...' : 'Pay & Book Seats'}
          </button>
        </div>
      </div>
    </div>
  );
}
