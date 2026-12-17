import { useEffect, useState } from 'react'
import { getMovie } from '../api'

function formatDate(isoDate) {
    return new Date(`${isoDate}T00:00:00Z`).toLocaleDateString(undefined, {
        year: 'numeric', month: 'long', day: 'numeric', timeZone: 'UTC',
    })
}

function formatRuntime(minutes) {
    const hours = Math.floor(minutes / 60)
    return hours > 0 ? `${hours}h ${minutes % 60}m` : `${minutes}m`
}

export default function MovieDetails({ id, onClose }) {
    const [movie, setMovie] = useState(null)
    const [error, setError] = useState(null)

    useEffect(() => {
        getMovie(id)
            .then(setMovie)
            .catch((err) => setError(err.message))
    }, [id])

    return (
        <div className="overlay" onClick={onClose}>
            <div className="details" onClick={(event) => event.stopPropagation()}>
                <button className="close-button" onClick={onClose}>×</button>

                {error && <p className="message error">{error}</p>}
                {!movie && !error && <p className="message">Loading...</p>}

                {movie && (
                    <div className="details-content">
                        {movie.posterUrl && <img src={movie.posterUrl} alt={movie.title} />}
                        <div>
                            <h2>{movie.title}</h2>
                            {movie.originalTitle && movie.originalTitle !== movie.title && (
                                <p className="original-title">{movie.originalTitle}</p>
                            )}
                            {movie.tagline && <p className="tagline">{movie.tagline}</p>}

                            <ul className="facts">
                                <li>{movie.releaseDate ? formatDate(movie.releaseDate) : 'Release date unknown'}</li>
                                {movie.runtime !== null && <li>{formatRuntime(movie.runtime)}</li>}
                                <li>
                                    {movie.rating !== null
                                        ? `★ ${movie.rating} (${movie.voteCount.toLocaleString()} votes)`
                                        : 'No rating yet'}
                                </li>
                                {movie.genres.length > 0 && <li>{movie.genres.join(', ')}</li>}
                            </ul>

                            <p>{movie.overview ?? 'No overview available.'}</p>

                            {movie.imdbId && (
                                <a href={`https://www.imdb.com/title/${movie.imdbId}/`} target="_blank">
                                    View on IMDb
                                </a>
                            )}
                        </div>
                    </div>
                )}
            </div>
        </div>
    )
}
