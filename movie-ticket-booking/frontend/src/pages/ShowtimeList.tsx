import { useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useShowtimes } from '../hooks/useShowtimes';

export default function ShowtimeList() {
  const { movieId } = useParams<{ movieId: string }>();
  const parsedMovieId = movieId ? parseInt(movieId, 10) : undefined;
  
  const { data: showtimes, isLoading, isError, error } = useShowtimes(parsedMovieId);
  
  const [selectedLocation, setSelectedLocation] = useState('');

  if (isLoading) {
    return (
      <div className="glass-card" style={{ textAlign: 'center', padding: '4rem' }}>
        <h2 className="page-title">Loading Showtimes...</h2>
        <p className="page-subtitle">Finding halls and schedules for the selected movie.</p>
      </div>
    );
  }

  if (isError) {
    return (
      <div className="glass-card alert-error">
        <h3>Failed to load showtimes</h3>
        <p>{error instanceof Error ? error.message : 'An error occurred.'}</p>
      </div>
    );
  }

  const movieTitle = showtimes && showtimes.length > 0 ? showtimes[0].movieTitle : 'Selected Movie';

  const locations = showtimes ? Array.from(new Set(showtimes.map(s => s.location).filter(Boolean))) : [];
  const filteredShowtimes = showtimes ? showtimes.filter(s => selectedLocation === '' || s.location === selectedLocation) : [];

  return (
    <div>
      <Link to="/movies" className="back-link">
        &larr; Back to Movies
      </Link>
      
      <h1 className="page-title">{movieTitle}</h1>
      <p className="page-subtitle">Available Showtimes & Halls</p>

      {showtimes && showtimes.length > 0 && (
        <div className="glass-card" style={{ marginBottom: '2rem', padding: '1.5rem', display: 'flex', alignItems: 'center', gap: '1rem', flexWrap: 'wrap' }}>
          <label htmlFor="locationFilter" style={{ fontWeight: '600', color: 'var(--text-secondary)' }}>Filter by Location/City:</label>
          <select
            id="locationFilter"
            className="form-control"
            style={{ width: 'auto', minWidth: '200px', margin: 0 }}
            value={selectedLocation}
            onChange={(e) => setSelectedLocation(e.target.value)}
          >
            <option value="">All Cities / Locations</option>
            {locations.map((loc) => (
              <option key={loc} value={loc}>{loc}</option>
            ))}
          </select>
        </div>
      )}

      {!showtimes || showtimes.length === 0 ? (
        <div className="glass-card" style={{ textAlign: 'center' }}>
          <h3>No showtimes currently scheduled for this movie.</h3>
        </div>
      ) : filteredShowtimes.length === 0 ? (
        <div className="glass-card" style={{ textAlign: 'center' }}>
          <h3>No showtimes found in "{selectedLocation}". Try selecting another city.</h3>
        </div>
      ) : (
        <div className="showtime-grid">
          {filteredShowtimes.map((showtime) => {
            const dateStr = new Date(showtime.showtime).toLocaleString('en-US', {
              weekday: 'short',
              month: 'short',
              day: 'numeric',
              hour: '2-digit',
              minute: '2-digit',
            });

            return (
              <div key={showtime.id} className="glass-card showtime-card">
                <span className="showtime-hall">{showtime.hall}</span>
                <span className="showtime-time">{dateStr}</span>
                <div style={{ margin: '0.5rem 0', fontSize: '0.85rem', color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: '0.25rem' }}>
                  <span>📍 <strong>{showtime.location}</strong></span>
                  <span style={{ fontSize: '0.8rem', opacity: 0.9 }}>{showtime.address}</span>
                </div>
                <div style={{ marginTop: '0.75rem', marginBottom: '0.75rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderTop: '1px solid rgba(255,255,255,0.1)', paddingTop: '0.5rem' }}>
                  <span style={{ fontSize: '0.85rem', color: 'var(--text-secondary)' }}>Ticket Price</span>
                  <span style={{ fontWeight: '700', color: 'var(--primary)' }}>₹{showtime.price ? showtime.price.toFixed(2) : '0.00'}</span>
                </div>
                <Link to={`/seats/${showtime.id}`} className="btn btn-primary" style={{ width: '100%', marginTop: '0.5rem' }}>
                  Select Seats
                </Link>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
