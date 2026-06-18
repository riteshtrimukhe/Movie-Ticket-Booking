import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import client from '../api/client';


interface MovieListItem {
  id: number;
  title: string;
  durationMinutes: number;
  releaseDate: string;
}

export default function AdminDashboard() {
  // Movie Form State
  const [movieTitle, setMovieTitle] = useState('');
  const [movieDesc, setMovieDesc] = useState('');
  const [movieDuration, setMovieDuration] = useState('');
  const [movieReleaseDate, setMovieReleaseDate] = useState('');

  // Showtime Form State
  const [selectedMovieId, setSelectedMovieId] = useState('');
  const [showtimeDate, setShowtimeDate] = useState('');
  const [showtimeHall, setShowtimeHall] = useState('');
  const [showtimePrice, setShowtimePrice] = useState('');
  const [showtimeLocation, setShowtimeLocation] = useState('');
  const [showtimeAddress, setShowtimeAddress] = useState('');

  // UI Status State
  const [movieSuccess, setMovieSuccess] = useState<string | null>(null);
  const [movieError, setMovieError] = useState<string | null>(null);
  const [showtimeSuccess, setShowtimeSuccess] = useState<string | null>(null);
  const [showtimeError, setShowtimeError] = useState<string | null>(null);

  const [moviesList, setMoviesList] = useState<MovieListItem[]>([]);
  const [loadingMovies, setLoadingMovies] = useState(false);

  // Fetch all movies (large size) to populate the dropdown list
  const fetchMoviesList = async () => {
    setLoadingMovies(true);
    try {
      const res = await client.get('/movies/all?page=0&size=100');
      setMoviesList(res.data.content || []);
    } catch (err: any) {
      console.error('Failed to load movies list', err);
    } finally {
      setLoadingMovies(false);
    }
  };

  useEffect(() => {
    fetchMoviesList();
  }, []);

  const handleAddMovie = async (e: React.FormEvent) => {
    e.preventDefault();
    setMovieSuccess(null);
    setMovieError(null);

    try {
      const moviePayload = {
        title: movieTitle,
        description: movieDesc,
        durationMinutes: parseInt(movieDuration, 10),
        releaseDate: movieReleaseDate,
      };

      await client.post('/movies', moviePayload);
      setMovieSuccess(`Success: Movie "${movieTitle}" added successfully!`);
      setMovieTitle('');
      setMovieDesc('');
      setMovieDuration('');
      setMovieReleaseDate('');
      
      // Refresh the dropdown list
      fetchMoviesList();
    } catch (err: any) {
      setMovieError(err.message || 'Failed to add movie. Please check your inputs.');
    }
  };

  const handleAddShowtime = async (e: React.FormEvent) => {
    e.preventDefault();
    setShowtimeSuccess(null);
    setShowtimeError(null);

    try {
      const showtimePayload = {
        movieId: parseInt(selectedMovieId, 10),
        showtime: showtimeDate, // datetime-local format 'YYYY-MM-DDTHH:mm' matches LocalDateTime
        hall: showtimeHall,
        price: parseFloat(showtimePrice),
        location: showtimeLocation,
        address: showtimeAddress,
      };

      await client.post('/showtimes', showtimePayload);
      const selectedMovie = moviesList.find(m => m.id === parseInt(selectedMovieId, 10));
      setShowtimeSuccess(`Success: Showtime scheduled for "${selectedMovie?.title || 'Selected Movie'}" in ${showtimeHall}!`);
      
      setSelectedMovieId('');
      setShowtimeDate('');
      setShowtimeHall('');
      setShowtimePrice('');
      setShowtimeLocation('');
      setShowtimeAddress('');
    } catch (err: any) {
      setShowtimeError(err.message || 'Failed to add showtime. Please check your inputs.');
    }
  };

  return (
    <div>
      <Link to="/movies" className="back-link">
        &larr; Back to Client Site
      </Link>

      <h1 className="page-title">Admin Dashboard</h1>
      <p className="page-subtitle">Add new movies and schedule their showtimes.</p>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(450px, 1fr))', gap: '3rem', marginTop: '2.5rem' }}>
        
        {/* Card 1: Add Movie */}
        <div className="glass-card">
          <h2 style={{ marginBottom: '1.5rem', fontWeight: 800 }}>Add New Movie</h2>
          
          {movieSuccess && (
            <div className="alert-box alert-success" style={{ marginBottom: '1.5rem', padding: '0.85rem 1.25rem' }}>
              <span>{movieSuccess}</span>
              <button className="btn btn-secondary" style={{ padding: '0.2rem 0.5rem', fontSize: '0.8rem' }} onClick={() => setMovieSuccess(null)}>Dismiss</button>
            </div>
          )}

          {movieError && (
            <div className="alert-box alert-error" style={{ marginBottom: '1.5rem', padding: '0.85rem 1.25rem' }}>
              <span>{movieError}</span>
              <button className="btn btn-secondary" style={{ padding: '0.2rem 0.5rem', fontSize: '0.8rem', color: '#ff8888' }} onClick={() => setMovieError(null)}>Dismiss</button>
            </div>
          )}

          <form onSubmit={handleAddMovie}>
            <div className="form-group">
              <label className="form-label" htmlFor="movieTitle">Movie Title</label>
              <input 
                type="text" 
                id="movieTitle" 
                className="form-control" 
                placeholder="Enter movie title" 
                value={movieTitle}
                onChange={(e) => setMovieTitle(e.target.value)}
                required 
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="movieDesc">Description</label>
              <textarea 
                id="movieDesc" 
                className="form-control" 
                placeholder="Enter synopsis..." 
                rows={3} 
                style={{ resize: 'vertical' }}
                value={movieDesc}
                onChange={(e) => setMovieDesc(e.target.value)}
                required
              />
            </div>

            <div style={{ display: 'flex', gap: '1.5rem' }}>
              <div className="form-group" style={{ flex: 1 }}>
                <label className="form-label" htmlFor="movieDuration">Duration (mins)</label>
                <input 
                  type="number" 
                  id="movieDuration" 
                  className="form-control" 
                  placeholder="e.g. 148" 
                  min="1"
                  value={movieDuration}
                  onChange={(e) => setMovieDuration(e.target.value)}
                  required 
                />
              </div>

              <div className="form-group" style={{ flex: 1 }}>
                <label className="form-label" htmlFor="movieReleaseDate">Release Date</label>
                <input 
                  type="date" 
                  id="movieReleaseDate" 
                  className="form-control" 
                  value={movieReleaseDate}
                  onChange={(e) => setMovieReleaseDate(e.target.value)}
                  required 
                />
              </div>
            </div>

            <button type="submit" className="btn btn-primary" style={{ width: '100%', marginTop: '1rem' }}>
              Create Movie
            </button>
          </form>
        </div>

        {/* Card 2: Add Showtime */}
        <div className="glass-card">
          <h2 style={{ marginBottom: '1.5rem', fontWeight: 800 }}>Schedule Showtime</h2>
          
          {showtimeSuccess && (
            <div className="alert-box alert-success" style={{ marginBottom: '1.5rem', padding: '0.85rem 1.25rem' }}>
              <span>{showtimeSuccess}</span>
              <button className="btn btn-secondary" style={{ padding: '0.2rem 0.5rem', fontSize: '0.8rem' }} onClick={() => setShowtimeSuccess(null)}>Dismiss</button>
            </div>
          )}

          {showtimeError && (
            <div className="alert-box alert-error" style={{ marginBottom: '1.5rem', padding: '0.85rem 1.25rem' }}>
              <span>{showtimeError}</span>
              <button className="btn btn-secondary" style={{ padding: '0.2rem 0.5rem', fontSize: '0.8rem', color: '#ff8888' }} onClick={() => setShowtimeError(null)}>Dismiss</button>
            </div>
          )}

          <form onSubmit={handleAddShowtime}>
            <div className="form-group">
              <label className="form-label" htmlFor="selectMovie">Select Movie</label>
              <select 
                id="selectMovie" 
                className="form-control"
                value={selectedMovieId}
                onChange={(e) => setSelectedMovieId(e.target.value)}
                required
              >
                <option value="">-- Choose Movie --</option>
                {moviesList.map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.title} ({m.durationMinutes} mins)
                  </option>
                ))}
              </select>
              {loadingMovies && <span style={{ fontSize: '0.85rem', color: 'var(--text-secondary)' }}>Loading movies...</span>}
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="showtimeDate">Date & Time</label>
              <input 
                type="datetime-local" 
                id="showtimeDate" 
                className="form-control" 
                value={showtimeDate}
                onChange={(e) => setShowtimeDate(e.target.value)}
                required 
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="showtimeHall">Theatre Hall</label>
              <input 
                type="text" 
                id="showtimeHall" 
                className="form-control" 
                placeholder="e.g. Hall A, IMAX Hall 1" 
                value={showtimeHall}
                onChange={(e) => setShowtimeHall(e.target.value)}
                required 
              />
            </div>

             <div className="form-group">
              <label className="form-label" htmlFor="showtimePrice">Ticket Price (INR)</label>
              <input 
                type="number" 
                step="0.01"
                min="0.01"
                id="showtimePrice" 
                className="form-control" 
                placeholder="e.g. 250.00" 
                value={showtimePrice}
                onChange={(e) => setShowtimePrice(e.target.value)}
                required 
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="showtimeLocation">City / Location</label>
              <input 
                type="text" 
                id="showtimeLocation" 
                className="form-control" 
                placeholder="e.g. Mumbai, Delhi, Bangalore" 
                value={showtimeLocation}
                onChange={(e) => setShowtimeLocation(e.target.value)}
                required 
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="showtimeAddress">Theatre Address</label>
              <input 
                type="text" 
                id="showtimeAddress" 
                className="form-control" 
                placeholder="e.g. PVR Phoenix Mall, Lower Parel" 
                value={showtimeAddress}
                onChange={(e) => setShowtimeAddress(e.target.value)}
                required 
              />
            </div>

            <button 
              type="submit" 
              className="btn btn-primary" 
              style={{ width: '100%', marginTop: '1rem' }}
              disabled={moviesList.length === 0}
            >
              Schedule Showtime
            </button>
          </form>
        </div>

      </div>
    </div>
  );
}
