export class ApiError extends Error {
    constructor(status, message) {
        super(message)
        this.status = status
    }
}

async function request(path, signal) {
    let response
    try {
        response = await fetch(path, { signal, headers: { Accept: 'application/json' } })
    } catch (error) {
        if (error.name === 'AbortError') {
            throw error
        }
        throw new ApiError(0, 'Could not reach the server. Is the backend running?')
    }

    if (!response.ok) {
        let message = `Request failed with status ${response.status}`
        try {
            const body = await response.json()
            if (body.message) {
                message = body.message
            }
        } catch {
        }
        throw new ApiError(response.status, message)
    }

    return response.json()
}

function setIfPresent(params, name, value) {
    if (value !== undefined && value !== null && value !== '') {
        params.set(name, value)
    }
}

export function searchMovies({ query, page = 1, year, genre, minRating, sort }, signal) {
    const params = new URLSearchParams({ query, page: String(page) })
    setIfPresent(params, 'year', year)
    setIfPresent(params, 'genre', genre)
    setIfPresent(params, 'minRating', minRating)
    setIfPresent(params, 'sort', sort)
    return request(`/api/movies?${params}`, signal)
}

export function getMovie(id, signal) {
    return request(`/api/movies/${encodeURIComponent(id)}`, signal)
}