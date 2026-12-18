import { useState } from 'react';
import { Shield, Lock, Unlock, Sparkles, AlertTriangle, CheckCircle2, Wand2 } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

const EXAMPLE_TEXT =
  'My name is John Abraham. I am studying in Oriental College of Technology. My branch is CSE and I am currently in 8th semester. I scored 90% in the university examination. I am living currently in Bhopal, and hobbies include dancing and watching cricket.';

const ENTITY_BADGE_STYLES = {
  name: 'bg-violet-100 text-violet-800 border-violet-200 dark:bg-violet-950/60 dark:text-violet-300 dark:border-violet-800',
  'institute/college/university': 'bg-sky-100 text-sky-800 border-sky-200 dark:bg-sky-950/60 dark:text-sky-300 dark:border-sky-800',
  'address/location': 'bg-emerald-100 text-emerald-800 border-emerald-200 dark:bg-emerald-950/60 dark:text-emerald-300 dark:border-emerald-800',
  email: 'bg-amber-100 text-amber-800 border-amber-200 dark:bg-amber-950/60 dark:text-amber-300 dark:border-amber-800',
  phone: 'bg-rose-100 text-rose-800 border-rose-200 dark:bg-rose-950/60 dark:text-rose-300 dark:border-rose-800',
  identifier: 'bg-fuchsia-100 text-fuchsia-800 border-fuchsia-200 dark:bg-fuchsia-950/60 dark:text-fuchsia-300 dark:border-fuchsia-800',
};

export default function PrivacyRedaction() {
  const { refreshProfile } = useAuth();
  const [rawText, setRawText] = useState('');
  const [epsilon, setEpsilon] = useState(1.0);
  const [strictMode, setStrictMode] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState(null);

  const handleAnalyze = async (e) => {
    e.preventDefault();
    if (!rawText.trim()) return;
    setLoading(true);
    setError('');
    try {
      const { data } = await api.post('/redaction/analyze', {
        rawText,
        epsilon: Number(epsilon),
        strictMode,
      });
      setResult(data);
      await refreshProfile();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to analyze privacy');
    } finally {
      setLoading(false);
    }
  };

  const renderHighlightedText = () => {
    if (!result || !result.piiMetadata || result.piiMetadata.length === 0) {
      return <span>{rawText}</span>;
    }
    const entities = result.piiMetadata.filter((e) => e.text && e.text !== '[MASKED]');
    if (entities.length === 0) {
      return <span className="italic text-slate-500 dark:text-slate-400">Original text hidden in Strict DP Mode to prevent count/entity leakage.</span>;
    }

    let parts = [rawText];
    entities.forEach((entity) => {
      const nextParts = [];
      parts.forEach((part) => {
        if (typeof part !== 'string') {
          nextParts.push(part);
          return;
        }
        const idx = part.indexOf(entity.text);
        if (idx === -1) {
          nextParts.push(part);
        } else {
          if (idx > 0) nextParts.push(part.slice(0, idx));
          nextParts.push(
            <mark
              key={`${entity.text}-${idx}-${Math.random()}`}
              className="bg-gradient-to-r from-amber-200 to-yellow-200 dark:from-amber-400/30 dark:to-yellow-400/30 text-slate-900 dark:text-amber-100 font-semibold px-1.5 py-0.5 rounded-md border border-amber-300/60 dark:border-amber-500/40"
            >
              {entity.text}
            </mark>
          );
          if (idx + entity.text.length < part.length) {
            nextParts.push(part.slice(idx + entity.text.length));
          }
        }
      });
      parts = nextParts;
    });
    return parts;
  };

  return (
    <div className="space-y-6">
      {/* Main Input Card */}
      <section className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-lg shadow-slate-200/50 dark:shadow-black/30 p-6 sm:p-8">
        <div className="text-center mb-6">
          <div className="inline-flex items-center gap-2.5 px-3.5 py-1 rounded-full bg-indigo-50 dark:bg-indigo-950/60 border border-indigo-200 dark:border-indigo-800 text-xs font-semibold text-indigo-700 dark:text-indigo-300 mb-2">
            <Sparkles className="w-3.5 h-3.5 text-teal-500" />
            Differential Privacy &amp; Generative AI Redaction
          </div>
          <h2 className="text-2xl sm:text-3xl font-bold tracking-tight bg-gradient-to-r from-[#1F3864] via-indigo-600 to-teal-600 dark:from-white dark:via-cyan-300 dark:to-emerald-300 bg-clip-text text-transparent">
            AI-Driven Personal Data Privacy Assistant
          </h2>
        </div>

        <form onSubmit={handleAnalyze} className="space-y-5">
          <div>
            <div className="flex items-center justify-between mb-2">
              <label htmlFor="input-data" className="block text-sm font-semibold text-slate-800 dark:text-slate-200">
                Input Data
              </label>
              <button
                type="button"
                onClick={() => setRawText(EXAMPLE_TEXT)}
                className="btn-fun inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-indigo-50 dark:bg-indigo-950/60 hover:bg-indigo-100 dark:hover:bg-indigo-900/70 text-xs font-semibold text-indigo-700 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-800 cursor-pointer"
              >
                <Wand2 className="w-3.5 h-3.5" /> Insert sample text
              </button>
            </div>
            <textarea
              id="input-data"
              rows={4}
              value={rawText}
              onChange={(e) => setRawText(e.target.value)}
              placeholder="Enter personal text to scan for sensitive PII and apply Differential Privacy..."
              className="w-full rounded-2xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800/80 px-4 py-3 text-sm text-slate-800 dark:text-slate-100 leading-relaxed focus:border-indigo-500 dark:focus:border-teal-400 focus:ring-4 focus:ring-indigo-500/15 outline-none transition"
            />
          </div>

          <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 pt-1">
            <div className="flex-1 bg-slate-50/80 dark:bg-slate-800/50 p-4 rounded-2xl border border-slate-200/80 dark:border-slate-700/70">
              <div className="flex items-center justify-between mb-2">
                <label htmlFor="epsilon-slider" className="text-sm font-semibold text-slate-800 dark:text-slate-200">
                  Privacy Budget (&epsilon;):{' '}
                  <span className="font-mono-num px-2 py-0.5 rounded-lg bg-indigo-100 dark:bg-indigo-950 text-indigo-700 dark:text-cyan-300 font-bold">
                    {Number(epsilon).toFixed(2)}
                  </span>
                </label>
                <span className={`text-xs font-semibold px-2.5 py-0.5 rounded-full ${
                  epsilon <= 0.5
                    ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300'
                    : epsilon <= 1.2
                    ? 'bg-blue-100 text-blue-800 dark:bg-blue-950 dark:text-blue-300'
                    : 'bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-300'
                }`}>
                  {epsilon <= 0.5 ? 'Strong Privacy (High Noise)' : epsilon <= 1.2 ? 'Balanced DP Guarantee' : 'Higher Utility (Lower Noise)'}
                </span>
              </div>
              <input
                id="epsilon-slider"
                type="range"
                min="0.1"
                max="5.0"
                step="0.1"
                value={epsilon}
                onChange={(e) => setEpsilon(parseFloat(e.target.value))}
                className="w-full accent-indigo-600 dark:accent-teal-400 cursor-pointer"
              />
              <div className="flex justify-between text-xs text-slate-500 dark:text-slate-400 mt-1">
                <span>Lower &epsilon; = More Privacy (More Noise)</span>
                <span>Higher &epsilon; = Less Privacy (Less Noise)</span>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={() => setStrictMode((v) => !v)}
                className={`btn-fun inline-flex items-center gap-2 px-4 py-3 rounded-2xl border text-xs font-semibold cursor-pointer ${
                  strictMode
                    ? 'bg-gradient-to-r from-emerald-500/15 to-teal-500/15 border-emerald-400 text-emerald-800 dark:text-emerald-300 shadow-sm shadow-emerald-500/10'
                    : 'bg-white dark:bg-slate-800 border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700'
                }`}
                title="Strict DP Mode masks PII locally before calling external LLMs and hides True Count"
              >
                {strictMode ? <Lock className="w-4 h-4 text-emerald-500" /> : <Unlock className="w-4 h-4 text-slate-500 dark:text-slate-400" />}
                {strictMode ? 'Strict DP Mode: ON' : 'Standard Mode (Shows True Count)'}
              </button>

              <button
                type="submit"
                disabled={loading || !rawText.trim()}
                className="btn-fun inline-flex items-center gap-2 px-6 py-3 rounded-2xl bg-gradient-to-r from-indigo-600 via-blue-600 to-teal-500 animate-gradient-x text-white text-sm font-bold shadow-lg shadow-indigo-500/25 disabled:opacity-50 cursor-pointer"
              >
                <Shield className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
                {loading ? 'Analyzing...' : 'Analyze Privacy'}
              </button>
            </div>
          </div>
        </form>

        {error && (
          <div className="mt-4 p-3 rounded-xl bg-red-50 dark:bg-red-950/60 border border-red-200 dark:border-red-800 text-sm text-red-700 dark:text-red-300 flex items-center gap-2 animate-pop-in">
            <AlertTriangle className="w-4 h-4 shrink-0" />
            <span>{error}</span>
          </div>
        )}
      </section>

      {/* Output Dashboard */}
      {result && (
        <div className="space-y-5">
          {/* DP Risk Score Card */}
          <section className="animate-pop-in relative overflow-hidden bg-gradient-to-br from-indigo-50 via-blue-50 to-teal-50 dark:from-slate-900 dark:via-indigo-950/60 dark:to-teal-950/40 border border-indigo-200/80 dark:border-indigo-800/70 rounded-3xl p-6 text-center shadow-lg shadow-indigo-500/10">
            <p className="text-sm font-semibold text-slate-700 dark:text-slate-300">Privacy Risk Score (DP Protected)</p>
            <p className="font-mono-num text-5xl font-extrabold bg-gradient-to-r from-indigo-600 via-blue-600 to-teal-500 dark:from-cyan-300 dark:to-emerald-300 bg-clip-text text-transparent mt-2 tabular-nums">
              {Number(result.riskMetric).toFixed(2)}
            </p>
            <p className="text-xs text-slate-600 dark:text-slate-400 mt-2">
              {result.strictMode
                ? `True Count: Hidden (Strict DP Mode) | Noise added via Laplace Mechanism (ε=${Number(result.privacyBudget).toFixed(2)})`
                : `True Count: ${result.truePiiCount} | Noise added via Laplace Mechanism (ε=${Number(result.privacyBudget).toFixed(2)})`}
              {' · '}Provider: <span className="font-semibold text-indigo-700 dark:text-cyan-300">{result.aiProviderUsed}</span>
            </p>
          </section>

          {/* Detected Sensitive Data Panel */}
          <section className="animate-fade-up bg-white/90 dark:bg-slate-900/90 backdrop-blur-md border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-md">
            <h3 className="text-base font-bold text-[#1F3864] dark:text-white mb-3">Original Text &amp; Sensitive Data Detected</h3>
            <p className="text-sm text-slate-800 dark:text-slate-200 leading-relaxed bg-slate-50 dark:bg-slate-800/80 p-4 rounded-2xl border border-slate-200/70 dark:border-slate-700">
              {renderHighlightedText()}
            </p>

            {result.piiMetadata && result.piiMetadata.length > 0 ? (
              <div className="mt-4 grid grid-cols-1 md:grid-cols-2 gap-2.5">
                {result.piiMetadata.map((item, i) => {
                  const badgeClass =
                    ENTITY_BADGE_STYLES[item.type] ||
                    'bg-slate-100 text-slate-800 border-slate-200 dark:bg-slate-800 dark:text-slate-200 dark:border-slate-700';
                  return (
                    <div
                      key={i}
                      className="flex items-start gap-2.5 p-3 rounded-2xl bg-slate-50/70 dark:bg-slate-800/50 border border-slate-200/70 dark:border-slate-700/60 hover:border-indigo-300 dark:hover:border-teal-700 transition"
                    >
                      <span className={`px-2 py-0.5 rounded-lg border text-[11px] font-bold uppercase shrink-0 ${badgeClass}`}>
                        {item.type}
                      </span>
                      <div className="text-xs sm:text-sm">
                        <p className="font-semibold text-slate-900 dark:text-white">{item.text}</p>
                        <p className="text-slate-500 dark:text-slate-400">{item.reason}</p>
                      </div>
                    </div>
                  );
                })}
              </div>
            ) : (
              <p className="mt-3 text-sm text-emerald-700 dark:text-emerald-400 flex items-center gap-1.5">
                <CheckCircle2 className="w-4 h-4" /> No high-risk PII detected in the input text.
              </p>
            )}
          </section>

          {/* Generative AI Redaction Panel */}
          <section className="animate-fade-up bg-white/90 dark:bg-slate-900/90 backdrop-blur-md border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-md">
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-base font-bold text-[#1F3864] dark:text-white flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-teal-500" />
                Generative AI Redaction
              </h3>
              <span className="font-mono-num text-xs font-semibold px-3 py-1 rounded-full bg-emerald-50 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800">
                Budget Cost: {Number(result.epsilonCost).toFixed(2)} &epsilon;
              </span>
            </div>
            <p className="text-sm text-emerald-900 dark:text-emerald-300 font-medium leading-relaxed bg-gradient-to-r from-emerald-50/80 to-teal-50/80 dark:from-emerald-950/30 dark:to-teal-950/30 p-4 rounded-2xl border border-emerald-200/70 dark:border-emerald-800/70">
              {result.redactedContent}
            </p>
          </section>
        </div>
      )}
    </div>
  );
}
