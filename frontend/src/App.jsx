import { useEffect, useState } from 'react'
import { searchMovies } from './api'
import SearchForm from './components/SearchForm'
import MovieList from './components/MovieList'
import Pagination from './components/Pagination'
import MovieDetails from './components/MovieDetails'
import './App.css'

export default function App() {
  const [criteria, setCriteria] = useState(null)
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState(null)
  const [selectedId, setSelectedId] = useState(null)

  useEffect(() => {
    if (!criteria) {
      return
    }
    const controller = new AbortController()
    setLoading(true)
    setError(null)

    searchMovies(criteria, controller.signal)
        .then(setResult)
        .catch((err) => {
          if (err.name !== 'AbortError') {
            setError(err.message)
            setResult(null)
          }
        })
        .finally(() => {
          if (!controller.signal.aborted) {
            setLoading(false)
          }
        })

    return () => controller.abort()
  }, [criteria])

  function handleSearch(values) {
    setCriteria({ ...values, page: 1 })
  }

  function handlePageChange(page) {
    setCriteria((current) => ({ ...current, page }))
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  return (
      <div className="app">
        <header className="app-header">
          <h1>MovieFinder</h1>
        </header>

        <main>
          <SearchForm onSearch={handleSearch} disabled={loading} />

          {error && <p className="message error">{error}</p>}
          {loading && <p className="message">Loading...</p>}

          {result && !loading && (
              <>
                <p className="message">
                  {result.totalResults} {result.totalResults === 1 ? 'result' : 'results'}
                </p>
                {result.resultsLimited && (
                    <p className="message note">
                      Filters and sorting were applied to the 100 most relevant results.
                    </p>
                )}
                <MovieList movies={result.results} onSelect={setSelectedId} />
                <Pagination
                    page={result.page}
                    totalPages={result.totalPages}
                    onPageChange={handlePageChange}
                />
              </>
          )}
        </main>

        {selectedId && <MovieDetails id={selectedId} onClose={() => setSelectedId(null)} />}

        <footer className="app-footer">
          Movie data provided by TMDB. This product uses the TMDB API but is not endorsed or certified by TMDB.
        </footer>
      </div>

  )
}
