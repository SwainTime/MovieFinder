import { useState } from 'react'

const EMPTY_FORM = { query: '', year: '', genre: '', minRating: '', sort: '' }

export default function SearchForm({ onSearch, disabled }) {
    const [values, setValues] = useState(EMPTY_FORM)

    function handleChange(event) {
        const { name, value } = event.target
        setValues((current) => ({ ...current, [name]: value }))
    }

    function handleSubmit(event) {
        event.preventDefault()
        if (!values.query.trim()) {
            return
        }
        onSearch(values)
    }

    return (
        <form className="search-form" onSubmit={handleSubmit}>
            <div className="field field-query">
                <label>Title</label>
                <input name="query" type="search" value={values.query} onChange={handleChange}
                       placeholder="e.g. Fight Club" maxLength={100} required />
            </div>

            <div className="field">
                <label>Year</label>
                <input name="year" type="number" value={values.year} onChange={handleChange}
                       min={1874} max={2100} />
            </div>

            <div className="field">
                <label>Genre</label>
                <input name="genre" value={values.genre} onChange={handleChange}
                       placeholder="e.g. Action" maxLength={50} />
            </div>

            <div className="field">
                <label>Min. rating</label>
                <input name="minRating" type="number" value={values.minRating} onChange={handleChange}
                       min={0} max={10} step={0.5} />
            </div>

            <div className="field">
                <label>Sort by</label>
                <select name="sort" value={values.sort} onChange={handleChange}>
                    <option value="">Relevance</option>
                    <option value="rating">Rating</option>
                    <option value="releaseDate">Release date</option>
                </select>
            </div>

            <button disabled={disabled}>Search</button>
        </form>
    )
}
