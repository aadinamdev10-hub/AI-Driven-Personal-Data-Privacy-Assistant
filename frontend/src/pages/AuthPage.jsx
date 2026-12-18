import { useState } from 'react';
import { ShieldCheck, UserPlus, LogIn, Sparkles, Sun, Moon } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';

function formatProviderName(provider) {
  if (!provider || provider === 'local') return 'Local Privacy NLP';
  if (provider === 'gemini') return 'Google Gemini';
  if (provider === 'ollama') return 'Ollama Local LLM';
  return provider.toUpperCase();
}

export default function AuthPage() {
  const { login, register, systemHealth } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await login(email, password);
      } else {
        await register(name, email, password);
      }
    } catch (err) {
      if (!err.response || (err.response.status >= 500 && !err.response.data?.message)) {
        setError('Backend server is not reachable on port 8080. Start Spring Boot first.');
      } else {
        setError(err.response?.data?.message || err.response?.data?.error || 'Authentication failed');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen relative overflow-hidden bg-gradient-to-br from-slate-50 via-indigo-50/60 to-teal-50/70 dark:from-slate-950 dark:via-indigo-950/40 dark:to-slate-950 flex flex-col justify-center py-12 px-4 sm:px-6 lg:px-8 transition-colors duration-300">
      {/* Ambient Floating Background Blobs */}
      <div className="pointer-events-none absolute -top-24 -left-24 w-80 h-80 rounded-full bg-indigo-400/20 dark:bg-indigo-600/20 blur-3xl animate-float-slow" />
      <div className="pointer-events-none absolute -bottom-24 -right-24 w-96 h-96 rounded-full bg-teal-400/25 dark:bg-teal-500/15 blur-3xl animate-float-slow" />

      <button
        type="button"
        onClick={toggleTheme}
        aria-label={isDark ? 'Switch to Light Theme' : 'Switch to Dark Theme'}
        className="btn-fun absolute top-5 right-5 z-10 inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white/85 dark:bg-slate-900/85 backdrop-blur-md border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-700 dark:text-slate-200 shadow-sm cursor-pointer"
      >
        {isDark ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-indigo-600" />}
        {isDark ? 'Light Theme' : 'Dark Theme'}
      </button>

      <div className="relative z-10 sm:mx-auto sm:w-full sm:max-w-md text-center animate-fade-up">
        <div className="mx-auto w-16 h-16 rounded-2xl bg-gradient-to-br from-[#1F3864] via-indigo-600 to-teal-500 animate-gradient-x text-white flex items-center justify-center shadow-xl shadow-indigo-500/25 animate-float-slow">
          <ShieldCheck className="w-9 h-9 text-white" />
        </div>
        <h1 className="mt-5 text-2xl sm:text-3xl font-bold bg-gradient-to-r from-[#1F3864] via-indigo-600 to-teal-600 dark:from-white dark:via-cyan-300 dark:to-emerald-300 bg-clip-text text-transparent tracking-tight">
          AI-Driven Personal Data Privacy Assistant
        </h1>
        <p className="mt-1.5 text-sm text-slate-600 dark:text-slate-400">
          Differential Privacy &amp; Generative AI Governance Platform
        </p>
        <div className={`mt-3 inline-flex items-center gap-1.5 px-3.5 py-1 rounded-full border text-xs font-medium shadow-xs ${
          systemHealth.status === 'DOWN'
            ? 'bg-red-50 dark:bg-red-950/60 border-red-200 dark:border-red-800 text-red-700 dark:text-red-300'
            : 'bg-white/80 dark:bg-slate-900/80 backdrop-blur-sm border-teal-200 dark:border-teal-800 text-teal-800 dark:text-teal-300'
        }`}>
          <Sparkles className="w-3.5 h-3.5 text-teal-500" />
          {systemHealth.status === 'DOWN'
            ? 'Backend Offline (Start Spring Boot on :8080)'
            : <>AI Engine: <span className="font-semibold">{formatProviderName(systemHealth.aiProvider)}</span></>}
        </div>
      </div>

      <div className="relative z-10 mt-8 sm:mx-auto sm:w-full sm:max-w-md animate-pop-in">
        <div className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-xl py-8 px-6 shadow-xl shadow-slate-200/60 dark:shadow-black/40 border border-white/80 dark:border-slate-800 rounded-3xl sm:px-10">
          <div className="flex rounded-xl bg-slate-100 dark:bg-slate-800 p-1 mb-6" role="tablist">
            <button
              type="button"
              onClick={() => { setMode('login'); setError(''); }}
              className={`flex-1 py-2 text-sm font-semibold rounded-lg transition-all cursor-pointer ${
                mode === 'login'
                  ? 'bg-gradient-to-r from-[#1F3864] to-indigo-600 text-white shadow-sm'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => { setMode('register'); setError(''); }}
              className={`flex-1 py-2 text-sm font-semibold rounded-lg transition-all cursor-pointer ${
                mode === 'register'
                  ? 'bg-gradient-to-r from-[#1F3864] to-indigo-600 text-white shadow-sm'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              Register
            </button>
          </div>

          {error && (
            <div className="mb-4 p-3 rounded-xl bg-red-50 dark:bg-red-950/60 border border-red-200 dark:border-red-800 text-sm text-red-700 dark:text-red-300 animate-pop-in" role="alert">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            {mode === 'register' && (
              <div>
                <label htmlFor="name" className="block text-sm font-medium text-slate-700 dark:text-slate-300">Full Name</label>
                <input
                  id="name"
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Enter your full name"
                  className="mt-1 block w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3.5 py-2.5 text-sm focus:border-indigo-500 dark:focus:border-teal-400 focus:ring-2 focus:ring-indigo-500/20 outline-none transition"
                />
              </div>
            )}

            <div>
              <label htmlFor="email" className="block text-sm font-medium text-slate-700 dark:text-slate-300">Email Address</label>
              <input
                id="email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="mt-1 block w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3.5 py-2.5 text-sm focus:border-indigo-500 dark:focus:border-teal-400 focus:ring-2 focus:ring-indigo-500/20 outline-none transition"
              />
            </div>

            <div>
              <label htmlFor="password" className="block text-sm font-medium text-slate-700 dark:text-slate-300">Password</label>
              <input
                id="password"
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="mt-1 block w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3.5 py-2.5 text-sm focus:border-indigo-500 dark:focus:border-teal-400 focus:ring-2 focus:ring-indigo-500/20 outline-none transition"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="btn-fun w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl bg-gradient-to-r from-[#1F3864] via-indigo-600 to-teal-500 animate-gradient-x text-white text-sm font-semibold shadow-md shadow-indigo-500/25 disabled:opacity-60 cursor-pointer"
            >
              {mode === 'login' ? <LogIn className="w-4 h-4" /> : <UserPlus className="w-4 h-4" />}
              {submitting ? 'Please wait...' : mode === 'login' ? 'Sign In' : 'Create Account'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
