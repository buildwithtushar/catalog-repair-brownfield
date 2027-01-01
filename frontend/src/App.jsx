import { useCallback, useState } from 'react';
import { useProductSearch } from './useProductSearch.js';

export default function App() {
  const [username, setUsername] = useState('viewer');
  const [password, setPassword] = useState('');
  const [token, setToken] = useState('');
  const [role, setRole] = useState('');
  const [loginError, setLoginError] = useState('');
  const [actionError, setActionError] = useState('');

  const clearSession = useCallback((expired = false) => {
    setToken('');
    setRole('');
    setPassword('');
    setActionError('');
    setLoginError(expired ? 'Session expired. Please sign in again.' : '');
  }, []);
  const sessionExpired = useCallback(() => clearSession(true), [clearSession]);
  const search = useProductSearch(token, sessionExpired);

  async function login(event) {
    event.preventDefault();
    setLoginError('');
    try {
      const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password }),
      });
      if (!response.ok) throw new Error('Login failed');
      const body = await response.json();
      setToken(body.accessToken);
      setRole(body.role);
      setPassword('');
    } catch (failure) {
      setLoginError(failure.message || 'Login failed');
    }
  }

  async function hide(id) {
    setActionError('');
    try {
      const response = await fetch('/api/products/' + encodeURIComponent(id) + '/visibility', {
        method: 'PATCH',
        headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
        body: JSON.stringify({ active: false }),
      });
      if (response.status === 401) {
        sessionExpired();
        return;
      }
      if (!response.ok) throw new Error('Update failed: ' + response.status);
      search.refresh();
    } catch (failure) {
      setActionError(failure.message || 'Update failed');
    }
  }

  if (!token) return <main className="container py-5" style={{ maxWidth: 480 }}>
    <h1>Catalog Search</h1>
    <form onSubmit={login}>
      <label className="form-label" htmlFor="username">Username</label>
      <input className="form-control mb-3" id="username" value={username}
        onChange={event => setUsername(event.target.value)} required />
      <label className="form-label" htmlFor="password">Password</label>
      <input className="form-control mb-3" id="password" type="password" value={password}
        onChange={event => setPassword(event.target.value)} required />
      <button className="btn btn-primary">Sign in</button>
    </form>
    {loginError && <div role="alert" className="alert alert-danger mt-3">{loginError}</div>}
  </main>;

  return <main className="container py-4">
    <header className="d-flex justify-content-between align-items-center mb-4">
      <h1>Catalog Search</h1>
      <div>{role} <button className="btn btn-outline-secondary ms-2"
        onClick={() => clearSession()}>Sign out</button></div>
    </header>
    <div className="row g-3 mb-3">
      <div className="col-md-8">
        <label htmlFor="query" className="form-label">Name prefix</label>
        <input id="query" className="form-control" value={search.query}
          onChange={event => search.changeQuery(event.target.value)} />
      </div>
      <div className="col-md-4">
        <label htmlFor="category" className="form-label">Category</label>
        <select id="category" className="form-select" value={search.category}
          onChange={event => search.changeCategory(event.target.value)}>
          <option value="">All categories</option>
          {['TOOLS', 'OFFICE', 'ELECTRONICS'].map(category => <option key={category}>{category}</option>)}
        </select>
      </div>
    </div>
    {(search.error || actionError) &&
      <div role="alert" className="alert alert-danger">{search.error || actionError}</div>}
    {search.busy && <p role="status">Searching…</p>}
    {!search.busy && !search.error && <>
      <p aria-live="polite">{search.result.total} matches</p>
      <div className="table-responsive"><table className="table table-striped">
        <thead><tr><th>Name</th><th>Category</th><th>Price</th>{role === 'ADMIN' && <th>Action</th>}</tr></thead>
        <tbody>{search.result.items.map(product => <tr key={product.id}>
          <td>{product.name}</td><td>{product.category}</td><td>${(product.priceCents / 100).toFixed(2)}</td>
          {role === 'ADMIN' && <td><button className="btn btn-sm btn-outline-danger"
            onClick={() => hide(product.id)}>Hide</button></td>}
        </tr>)}</tbody>
      </table></div>
      {!search.result.items.length && <p>No matching products.</p>}
    </>}
    <button className="btn btn-outline-primary me-2" disabled={search.busy || search.page === 0}
      onClick={search.previousPage}>Previous</button>
    <span>Page {search.page + 1} of {Math.max(1, search.result.totalPages)}</span>
    <button className="btn btn-outline-primary ms-2"
      disabled={search.busy || search.page >= 1000 || search.page + 1 >= search.result.totalPages}
      onClick={search.nextPage}>Next</button>
  </main>;
}
