import { useState, type FormEvent } from 'react';
import { Link, useNavigate, Navigate } from 'react-router-dom';
import { useAppSelector, useAppDispatch } from '../store/hooks';
import { setCredentials } from '../store/authSlice';
import { apiRegister, apiLogin } from '../api/auth';

export default function RegisterPage() {
  const { user } = useAppSelector(state => state.auth);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  if (user) return <Navigate to="/" replace />;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await apiRegister(name, email, password);
      const { token, user } = await apiLogin(email, password);
      dispatch(setCredentials({ token, user }));
      navigate('/');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Regisztráció sikertelen');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="page-container">
      <div className="auth-card">
        <h1 className="page-title">Regisztráció</h1>
        <p className="page-subtitle">
          Van már fiókod?{' '}
          <Link to="/login" className="auth-link">Jelentkezz be</Link>
        </p>

        <form onSubmit={handleSubmit}>
          <div className="field">
            <label className="field-label">Név</label>
            <input
              className="field-input"
              type="text"
              autoComplete="name"
              required
              value={name}
              onChange={e => setName(e.target.value)}
            />
          </div>

          <div className="field">
            <label className="field-label">Email</label>
            <input
              className="field-input"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={e => setEmail(e.target.value)}
            />
          </div>

          <div className="field">
            <label className="field-label">Jelszó</label>
            <input
              className="field-input"
              type="password"
              autoComplete="new-password"
              minLength={6}
              required
              value={password}
              onChange={e => setPassword(e.target.value)}
            />
          </div>

          {error && <p className="auth-error">{error}</p>}

          <div className="btn-stack" style={{ marginTop: 20 }}>
            <button className="btn btn-primary" type="submit" disabled={loading}>
              {loading ? 'Regisztráció...' : 'Regisztráció'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
