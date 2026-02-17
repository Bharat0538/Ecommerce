import { useState } from 'react';
import type { FormEvent } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { services } from '../api/services';
import { useAppStore } from '../store/useAppStore';

export function AuthPage() {
  const navigate = useNavigate();
  const { email, password, setSession, token } = useAppStore();

  const [loginEmail, setLoginEmail] = useState(email);
  const [loginPassword, setLoginPassword] = useState(password);
  const [registerEmail, setRegisterEmail] = useState(email);
  const [registerPassword, setRegisterPassword] = useState(password);
  const [firstName, setFirstName] = useState('Store');
  const [lastName, setLastName] = useState('User');
  const [phoneNumber, setPhoneNumber] = useState('+12345678901');
  const [message, setMessage] = useState('');

  if (token) {
    return <Navigate to="/" replace />;
  }

  async function register(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const result = await services.user.register({
      email: registerEmail,
      password: registerPassword,
      firstName,
      lastName,
      phoneNumber,
    });

    if ((result as any)?.userId || String((result as any)?.message || '').toLowerCase().includes('successful')) {
      setLoginEmail(registerEmail);
      setLoginPassword(registerPassword);
      setMessage('Registration successful. You can now login.');
    } else {
      setMessage((result as any)?.message || 'Registration failed');
    }
  }

  async function login(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const res = await services.user.login({ email: loginEmail, password: loginPassword, rememberMe: false });
    const accessToken = (res as { accessToken?: string }).accessToken || '';
    if (accessToken) {
      setSession(loginEmail, loginPassword, accessToken);
      setMessage('Logged in successfully');
      navigate('/');
      return;
    }
    setMessage((res as any)?.message || 'Login failed');
  }

  return (
    <div className="page">
      <section className="hero">
        <div>
          <h2>Account</h2>
          <p>Create an account, sign in, and manage your profile details.</p>
        </div>
      </section>

      {message ? <div className="toast">{message}</div> : null}

      <section className="auth-layout">
        <article className="panel-lite">
          <h3>Register</h3>
          <p className="hint">Create a new customer account.</p>

          <form className="auth-form" onSubmit={register}>
            <input placeholder="Email" type="email" value={registerEmail} onChange={(e) => setRegisterEmail(e.target.value)} required />
            <input placeholder="Password" type="password" value={registerPassword} onChange={(e) => setRegisterPassword(e.target.value)} required />
            <input placeholder="First name" value={firstName} onChange={(e) => setFirstName(e.target.value)} required />
            <input placeholder="Last name" value={lastName} onChange={(e) => setLastName(e.target.value)} required />
            <input placeholder="Phone" value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} required />
            <div className="actions-row">
              <button type="submit">Create account</button>
            </div>
          </form>
        </article>

        <article className="panel-lite">
          <h3>Login</h3>
          <p className="hint">Use your registered credentials to sign in.</p>
          <form className="auth-form" onSubmit={login}>
            <input placeholder="Email" type="email" value={loginEmail} onChange={(e) => setLoginEmail(e.target.value)} required />
            <input placeholder="Password" type="password" value={loginPassword} onChange={(e) => setLoginPassword(e.target.value)} required />
            <div className="actions-row">
              <button type="submit">Login</button>
            </div>
          </form>
        </article>
      </section>
    </div>
  );
}
