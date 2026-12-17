export default function MovieList({ movies, onSelect }) {
    if (movies.length === 0) {
        return <p className="message">No movies found.</p>
    }

    return (
        <ul className="movie-list">
            {movies.map((movie) => (
                <li key={movie.id}>
                    <button type="button" className="movie-card" onClick={() => onSelect(movie.id)}>
                        {movie.posterUrl
                            ? <img src={movie.posterUrl} alt={`Poster of ${movie.title}`} loading="lazy" />
                            : <div className="poster-placeholder">No poster</div>}
                        <span className="movie-title">{movie.title}</span>
                        <span className="movie-meta">
              {movie.releaseDate ? movie.releaseDate.slice(0, 4) : 'Unknown year'}
                            {' · '}
                            {movie.rating !== null ? `★ ${movie.rating}` : 'No rating'}
            </span>
                        {movie.genres.length > 0 && (
                            <span className="movie-genres">{movie.genres.join(', ')}</span>
                        )}
                    </button>
                </li>
            ))}
        </ul>
    )
}