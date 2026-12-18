import { useEffect, useState } from 'react';
import { Database, Plus, Trash2, KeyRound, Search } from 'lucide-react';
import api from '../api/client';

const CATEGORY_COLORS = {
  Healthcare: 'bg-rose-100 text-rose-800 dark:bg-rose-950/60 dark:text-rose-300',
  Finance: 'bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300',
  Education: 'bg-indigo-100 text-indigo-800 dark:bg-indigo-950/60 dark:text-indigo-300',
  Telemetry: 'bg-cyan-100 text-cyan-800 dark:bg-cyan-950/60 dark:text-cyan-300',
  Geolocation: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300',
};

export default function DataAndConsent() {
  const [assets, setAssets] = useState([]);
  const [policies, setPolicies] = useState([]);
  const [searchTerm, setSearchTerm] = useState('');
  const [searchError, setSearchError] = useState('');

  const [datasetName, setDatasetName] = useState('');
  const [category, setCategory] = useState('Healthcare');
  const [recordCountInput, setRecordCountInput] = useState(10);
  const [uploadMsg, setUploadMsg] = useState('');

  const [grantee, setGrantee] = useState('USR102');
  const [resource, setResource] = useState('financial_data');
  const [conditions, setConditions] = useState('Read-only DP aggregate (ε <= 1.0)');
  const [policyMsg, setPolicyMsg] = useState('');

  const loadData = async () => {
    const [aRes, pRes] = await Promise.all([
      api.get('/data/assets'),
      api.get('/access-control/policies'),
    ]);
    setAssets(aRes.data);
    setPolicies(pRes.data);
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleUpload = async (e) => {
    e.preventDefault();
    setUploadMsg('');
    const count = Math.max(1, Math.min(200, Number(recordCountInput) || 5));
    const records = Array.from({ length: count }, (_, i) => ({
      id: i + 1,
      metric: 100 + i * 3,
    }));
    await api.post('/data/assets', {
      datasetName,
      category,
      records,
      sensitivityScore: 0.85,
    });
    setDatasetName('');
    setUploadMsg('Dataset encrypted with AES-256-GCM and stored in PostgreSQL.');
    await loadData();
  };

  const handleDelete = async (id) => {
    await api.delete(`/data/assets/${id}`);
    await loadData();
  };

  const handlePolicy = async (action) => {
    setPolicyMsg('');
    const { data } = await api.put('/access-control/manage', {
      action,
      userId: grantee,
      resource,
      conditions,
      durationDays: 30,
    });
    setPolicyMsg(data.message);
    await loadData();
  };

  const handleSearch = async (e) => {
    e.preventDefault();
    setSearchError('');
    if (!searchTerm.trim()) {
      await loadData();
      return;
    }
    try {
      const { data } = await api.post('/database/search', { query: searchTerm });
      setAssets(data);
    } catch (err) {
      setSearchError(err.response?.data?.message || 'Invalid input detected');
    }
  };

  return (
    <div className="space-y-6">
      {/* Encrypted Datasets */}
      <section className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-md">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
          <div>
            <h3 className="text-base font-bold text-[#1F3864] dark:text-white flex items-center gap-2">
              <Database className="w-4 h-4 text-teal-500" /> AES-256-GCM Encrypted Personal Datasets
            </h3>
          </div>
          <form onSubmit={handleSearch} className="flex gap-2">
            <input
              type="text"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              placeholder="Safe search datasets..."
              className="rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-1.5 text-sm"
            />
            <button
              type="submit"
              className="btn-fun px-3.5 py-1.5 rounded-xl bg-slate-100 dark:bg-slate-800 hover:bg-indigo-50 dark:hover:bg-slate-700 text-slate-800 dark:text-slate-200 text-sm font-semibold inline-flex items-center gap-1 cursor-pointer"
            >
              <Search className="w-4 h-4" /> Search
            </button>
          </form>
        </div>

        {searchError && (
          <div className="mb-4 p-3 rounded-xl bg-red-50 dark:bg-red-950/60 border border-red-200 dark:border-red-800 text-sm text-red-700 dark:text-red-300 animate-pop-in">
            {searchError}
          </div>
        )}

        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="text-xs uppercase text-slate-500 dark:text-slate-400 bg-slate-50 dark:bg-slate-800/80 border-y border-slate-200 dark:border-slate-700">
              <tr>
                <th className="py-2.5 px-3">Dataset Name</th>
                <th className="py-2.5 px-3">Category</th>
                <th className="py-2.5 px-3">Records</th>
                <th className="py-2.5 px-3">Sensitivity</th>
                <th className="py-2.5 px-3 text-right">GDPR Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {assets.map((a) => (
                <tr key={a.id} className="hover:bg-indigo-50/40 dark:hover:bg-slate-800/50 transition-colors">
                  <td className="py-3 px-3 font-semibold text-[#1F3864] dark:text-slate-100">{a.datasetName}</td>
                  <td className="py-3 px-3">
                    <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${CATEGORY_COLORS[a.category] || 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300'}`}>
                      {a.category}
                    </span>
                  </td>
                  <td className="py-3 px-3 font-mono-num tabular-nums">{a.recordCount}</td>
                  <td className="py-3 px-3 font-mono-num tabular-nums">{Number(a.sensitivityScore).toFixed(2)}</td>
                  <td className="py-3 px-3 text-right">
                    <button
                      type="button"
                      onClick={() => handleDelete(a.id)}
                      className="btn-fun inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-semibold text-rose-600 dark:text-rose-400 hover:bg-rose-50 dark:hover:bg-rose-950/50 cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5" /> Erase
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Upload New Encrypted Dataset */}
        <form onSubmit={handleUpload} className="mt-5 pt-5 border-t border-slate-200 dark:border-slate-800 grid grid-cols-1 sm:grid-cols-4 gap-3 items-end">
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">New Dataset Name</label>
            <input
              type="text"
              required
              value={datasetName}
              onChange={(e) => setDatasetName(e.target.value)}
              placeholder="e.g. lab_reports"
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Category</label>
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
            >
              <option>Healthcare</option>
              <option>Finance</option>
              <option>Education</option>
              <option>Telemetry</option>
            </select>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Sample Records</label>
            <input
              type="number"
              min="1"
              max="200"
              value={recordCountInput}
              onChange={(e) => setRecordCountInput(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm font-mono-num"
            />
          </div>
          <button
            type="submit"
            className="btn-fun inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-xl bg-gradient-to-r from-[#1F3864] via-indigo-600 to-teal-500 text-white text-sm font-semibold shadow-md shadow-indigo-500/20 cursor-pointer"
          >
            <Plus className="w-4 h-4" /> Encrypt &amp; Store
          </button>
        </form>
        {uploadMsg && <p className="mt-2 text-xs text-emerald-700 dark:text-emerald-400 font-semibold animate-pop-in">{uploadMsg}</p>}
      </section>

      {/* Consent & Access Control */}
      <section className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-md">
        <h3 className="text-base font-bold text-[#1F3864] dark:text-white mb-4 flex items-center gap-2">
          <KeyRound className="w-4 h-4 text-amber-500" /> Consent &amp; Access Control Manager
        </h3>

        <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 items-end mb-5">
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Grantee / Service ID</label>
            <input
              type="text"
              value={grantee}
              onChange={(e) => setGrantee(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm font-mono-num"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Resource</label>
            <input
              type="text"
              value={resource}
              onChange={(e) => setResource(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Conditions</label>
            <input
              type="text"
              value={conditions}
              onChange={(e) => setConditions(e.target.value)}
              className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => handlePolicy('grant')}
              className="btn-fun flex-1 py-2 px-3 rounded-xl bg-gradient-to-r from-emerald-500 to-teal-500 text-white text-sm font-semibold shadow-sm shadow-emerald-500/20 cursor-pointer"
            >
              Grant
            </button>
            <button
              type="button"
              onClick={() => handlePolicy('revoke')}
              className="btn-fun flex-1 py-2 px-3 rounded-xl bg-gradient-to-r from-rose-500 to-red-600 text-white text-sm font-semibold shadow-sm shadow-rose-500/20 cursor-pointer"
            >
              Revoke
            </button>
          </div>
        </div>

        {policyMsg && <p className="mb-3 text-xs font-semibold text-emerald-700 dark:text-emerald-400 animate-pop-in">{policyMsg}</p>}

        <div className="space-y-2.5">
          {policies.map((p) => (
            <div key={p.id} className="flex flex-wrap items-center justify-between gap-2 p-3.5 rounded-2xl bg-slate-50/90 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 text-sm hover:border-indigo-300 dark:hover:border-teal-700 transition">
              <div>
                <span className="font-mono-num font-bold text-[#1F3864] dark:text-cyan-300">{p.granteeIdentifier}</span>
                <span className="text-slate-500 dark:text-slate-400"> &rarr; </span>
                <span className="font-semibold text-slate-800 dark:text-slate-200">{p.resourceName}</span>
                {p.conditions && <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">{p.conditions}</p>}
              </div>
              <span
                className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold ${
                  p.status === 'GRANTED'
                    ? 'bg-emerald-100 dark:bg-emerald-950/70 text-emerald-800 dark:text-emerald-300'
                    : 'bg-rose-100 dark:bg-rose-950/70 text-rose-700 dark:text-rose-300'
                }`}
              >
                <span className={`w-1.5 h-1.5 rounded-full ${p.status === 'GRANTED' ? 'bg-emerald-500' : 'bg-rose-500'}`} />
                {p.status}
              </span>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
