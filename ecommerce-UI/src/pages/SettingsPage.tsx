import { useState } from 'react';
import type { FormEvent } from 'react';
import { useAppStore } from '../store/useAppStore';

export function SettingsPage() {
  const { urls, setUrls, token, email, password, setSession, context, setContext } = useAppStore();
  const [formUrls, setFormUrls] = useState(urls);
  const [formToken, setFormToken] = useState(token);
  const [formEmail, setFormEmail] = useState(email);
  const [formPassword, setFormPassword] = useState(password);
  const [contextText, setContextText] = useState(JSON.stringify(context, null, 2));

  function saveSettings(e: FormEvent) {
    e.preventDefault();
    setUrls(formUrls);
    setSession(formEmail, formPassword, formToken);
    try {
      const parsed = JSON.parse(contextText);
      setContext(parsed);
      alert('Settings saved');
    } catch {
      alert('Context JSON is invalid');
    }
  }

  return (
    <div className="page">
      <h2>Settings</h2>
      <form className="panel form" onSubmit={saveSettings}>
        {Object.entries(formUrls).map(([k, v]) => (
          <label key={k}>{k}<input value={v} onChange={(e) => setFormUrls((prev) => ({ ...prev, [k]: e.target.value }))} /></label>
        ))}
        <label>Email<input value={formEmail} onChange={(e) => setFormEmail(e.target.value)} /></label>
        <label>Password<input value={formPassword} onChange={(e) => setFormPassword(e.target.value)} /></label>
        <label>Token<textarea rows={3} value={formToken} onChange={(e) => setFormToken(e.target.value)} /></label>
        <label>Context JSON<textarea rows={6} value={contextText} onChange={(e) => setContextText(e.target.value)} /></label>
        <button type="submit">Save</button>
      </form>
    </div>
  );
}
