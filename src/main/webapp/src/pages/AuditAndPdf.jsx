import { useEffect, useState } from 'react';
import { FileDown, ScrollText, RefreshCw } from 'lucide-react';
import api from '../api/client';

function getActionBadgeColor(action = '') {
  if (action.includes('SECURITY') || action.includes('REVOKED') || action.includes('ERASURE')) {
    return 'bg-rose-100 text-rose-800 dark:bg-rose-950/60 dark:text-rose-300';
  }
  if (action.includes('GRANTED') || action.includes('SEED')) {
    return 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300';
  }
  if (action.includes('REDACTION') || action.includes('AI')) {
    return 'bg-violet-100 text-violet-800 dark:bg-violet-950/60 dark:text-violet-300';
  }
  return 'bg-indigo-100 text-indigo-800 dark:bg-indigo-950/60 dark:text-indigo-300';
}

export default function AuditAndPdf() {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [downloading, setDownloading] = useState(false);

  const loadLogs = async () => {
    setLoading(true);
    try {
      const { data } = await api.get('/audit/logs');
      setLogs(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLogs();
  }, []);

  const downloadPdf = async () => {
    setDownloading(true);
    try {
      const response = await api.get('/audit/generate-report?download=true', {
        responseType: 'blob',
      });
      const url = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'audit_report.pdf');
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } finally {
      setDownloading(false);
    }
  };

  return (
    <section className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-md">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5">
        <div>
          <h3 className="text-base font-bold text-[#1F3864] dark:text-white flex items-center gap-2">
            <ScrollText className="w-4 h-4 text-teal-500" /> Immutable Privacy Audit Ledger
          </h3>
        </div>
        <div className="flex gap-2">
          <button
            type="button"
            onClick={loadLogs}
            className="btn-fun inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700 cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} /> Refresh
          </button>
          <button
            type="button"
            onClick={downloadPdf}
            disabled={downloading}
            className="btn-fun inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-gradient-to-r from-[#1F3864] via-indigo-600 to-teal-500 text-white text-xs font-semibold shadow-md shadow-indigo-500/20 cursor-pointer"
          >
            <FileDown className="w-4 h-4" />
            {downloading ? 'Generating PDF...' : 'Download audit_report.pdf'}
          </button>
        </div>
      </div>

      {loading ? (
        <p className="text-sm text-slate-500 dark:text-slate-400 py-6">Loading audit events...</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="text-xs uppercase text-slate-500 dark:text-slate-400 bg-slate-50 dark:bg-slate-800/80 border-y border-slate-200 dark:border-slate-700">
              <tr>
                <th className="py-2.5 px-3">Timestamp</th>
                <th className="py-2.5 px-3">Action</th>
                <th className="py-2.5 px-3">Mechanism</th>
                <th className="py-2.5 px-3">&epsilon; Spent</th>
                <th className="py-2.5 px-3">Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {logs.map((l) => (
                <tr key={l.id} className="hover:bg-indigo-50/40 dark:hover:bg-slate-800/50 transition-colors">
                  <td className="py-2.5 px-3 text-xs text-slate-500 dark:text-slate-400 whitespace-nowrap font-mono-num">
                    {new Date(l.createdAt).toLocaleString()}
                  </td>
                  <td className="py-2.5 px-3">
                    <span className={`px-2.5 py-0.5 rounded-lg text-[11px] font-bold ${getActionBadgeColor(l.action)}`}>
                      {l.action}
                    </span>
                  </td>
                  <td className="py-2.5 px-3 text-xs font-semibold text-slate-700 dark:text-slate-300 font-mono-num">
                    {l.mechanism || '-'}
                  </td>
                  <td className="py-2.5 px-3 font-mono-num tabular-nums font-semibold text-emerald-700 dark:text-emerald-400">
                    {Number(l.epsilonConsumed).toFixed(2)}
                  </td>
                  <td className="py-2.5 px-3 text-slate-600 dark:text-slate-300">{l.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
