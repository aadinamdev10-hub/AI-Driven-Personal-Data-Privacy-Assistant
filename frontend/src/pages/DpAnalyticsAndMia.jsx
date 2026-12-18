import { useEffect, useState } from 'react';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  ArcElement,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import { Line, Doughnut } from 'react-chartjs-2';
import { Activity, ShieldAlert, Play, Sliders } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, ArcElement, BarElement, Title, Tooltip, Legend);

export default function DpAnalyticsAndMia() {
  const { user, refreshProfile } = useAuth();
  const { isDark } = useTheme();
  const chartTextColor = isDark ? '#cbd5e1' : '#475569';
  const chartGridColor = isDark ? 'rgba(148, 163, 184, 0.15)' : 'rgba(148, 163, 184, 0.25)';

  const [miaResult, setMiaResult] = useState(null);
  const [miaLoading, setMiaLoading] = useState(false);
  const [miaEpsilon, setMiaEpsilon] = useState(0.5);

  const [dataset, setDataset] = useState('health_records');
  const [queryType, setQueryType] = useState('count');
  const [mechanism, setMechanism] = useState('LAPLACE');
  const [queryEps, setQueryEps] = useState(0.5);
  const [queryResult, setQueryResult] = useState(null);
  const [queryError, setQueryError] = useState('');

  const runMiaSimulation = async (eps = miaEpsilon) => {
    setMiaLoading(true);
    try {
      const { data } = await api.post('/security/membership-attack-test', {
        observations: 1000,
        epsilon: Number(eps),
      });
      setMiaResult(data);
    } finally {
      setMiaLoading(false);
    }
  };

  useEffect(() => {
    runMiaSimulation(0.5);
  }, []);

  const runDpQuery = async (e) => {
    e.preventDefault();
    setQueryError('');
    try {
      const { data } = await api.post('/privacy/laplace-query', {
        dataset,
        queryType,
        mechanism,
        epsilon: Number(queryEps),
      });
      setQueryResult(data);
      await refreshProfile();
    } catch (err) {
      setQueryError(err.response?.data?.message || 'DP Query failed');
    }
  };

  const budgetChartData = {
    labels: ['Spent ε', 'Remaining ε'],
    datasets: [
      {
        data: [user?.spentEpsilon ?? 0, user?.remainingEpsilon ?? 10],
        backgroundColor: ['#4f46e5', '#10b981'],
        borderWidth: 0,
      },
    ],
  };

  const miaChartData = miaResult
    ? {
        labels: miaResult.benchmarks.map((b) => `ε = ${b.epsilon}`),
        datasets: [
          {
            label: 'Query Accuracy (%)',
            data: miaResult.benchmarks.map((b) => b.queryAccuracyPct),
            borderColor: '#10b981',
            backgroundColor: 'rgba(16, 185, 129, 0.2)',
            tension: 0.35,
          },
          {
            label: 'Membership Inference Attack Accuracy (%)',
            data: miaResult.benchmarks.map((b) => b.attackAccuracyPct),
            borderColor: '#6366f1',
            backgroundColor: 'rgba(99, 102, 241, 0.2)',
            tension: 0.35,
          },
        ],
      }
    : null;

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Budget Consumption Doughnut */}
        <section className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-md flex flex-col items-center">
          <h3 className="text-base font-bold text-[#1F3864] dark:text-white self-start mb-4 flex items-center gap-2">
            <Activity className="w-4 h-4 text-emerald-500" /> Privacy Budget (&epsilon;) Meter
          </h3>
          <div className="w-48 h-48">
            <Doughnut
              data={budgetChartData}
              options={{
                cutout: '68%',
                plugins: { legend: { position: 'bottom', labels: { color: chartTextColor } } },
              }}
            />
          </div>
          <div className="mt-4 text-center text-sm text-slate-600 dark:text-slate-300">
            <p>
              <strong className="font-mono-num text-indigo-600 dark:text-emerald-400">
                {Number(user?.remainingEpsilon ?? 0).toFixed(2)}
              </strong>{' '}
              / <span className="font-mono-num">{Number(user?.maxEpsilonBudget ?? 10).toFixed(2)}</span> &epsilon; remaining
            </p>
            <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 font-mono-num">
              Queries executed: {user?.queryCount ?? 0} / {user?.maxQueries ?? 50}
            </p>
          </div>
        </section>

        {/* Live DP Numerical Query Engine */}
        <section className="lg:col-span-2 bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-md">
          <h3 className="text-base font-bold text-[#1F3864] dark:text-white mb-4 flex items-center gap-2">
            <Sliders className="w-4 h-4 text-indigo-500" /> Differential Privacy Numerical Query Tester
          </h3>
          <form onSubmit={runDpQuery} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Dataset</label>
              <select
                value={dataset}
                onChange={(e) => setDataset(e.target.value)}
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
              >
                <option value="health_records">health_records</option>
                <option value="financial_data">financial_data</option>
                <option value="academic_profile">academic_profile</option>
                <option value="fitness_activity">fitness_activity</option>
                <option value="location_history">location_history</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Query Type</label>
              <select
                value={queryType}
                onChange={(e) => setQueryType(e.target.value)}
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
              >
                <option value="count">COUNT</option>
                <option value="sum">SUM</option>
                <option value="avg">AVG</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Mechanism</label>
              <select
                value={mechanism}
                onChange={(e) => setMechanism(e.target.value)}
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm"
              >
                <option value="LAPLACE">Laplace (ε-DP)</option>
                <option value="GAUSSIAN">Gaussian (ε, δ-DP)</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">Epsilon (&epsilon;)</label>
              <input
                type="number"
                step="0.1"
                min="0.1"
                max="5.0"
                value={queryEps}
                onChange={(e) => setQueryEps(e.target.value)}
                className="w-full rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm font-mono-num"
              />
            </div>
            <div className="sm:col-span-2 lg:col-span-4 flex justify-end mt-1">
              <button
                type="submit"
                className="btn-fun inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-gradient-to-r from-[#1F3864] via-indigo-600 to-teal-500 text-white text-sm font-semibold shadow-md shadow-indigo-500/20 cursor-pointer"
              >
                <Play className="w-4 h-4" /> Execute DP Query
              </button>
            </div>
          </form>

          {queryError && (
            <div className="mt-4 p-3 rounded-xl bg-red-50 dark:bg-red-950/60 border border-red-200 dark:border-red-800 text-sm text-red-700 dark:text-red-300 animate-pop-in">
              {queryError}
            </div>
          )}

          {queryResult && (
            <div className="mt-4 grid grid-cols-2 sm:grid-cols-4 gap-3 animate-pop-in">
              <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700 text-center">
                <p className="text-xs text-slate-500 dark:text-slate-400">True Baseline</p>
                <p className="font-mono-num text-xl font-bold text-slate-800 dark:text-slate-100 mt-0.5">{queryResult.trueValue}</p>
              </div>
              <div className="p-3.5 rounded-2xl bg-indigo-50 dark:bg-indigo-950/50 border border-indigo-200 dark:border-indigo-800 text-center">
                <p className="text-xs text-indigo-700 dark:text-indigo-300">DP Noisy Output</p>
                <p className="font-mono-num text-xl font-bold text-indigo-600 dark:text-cyan-300 mt-0.5">{queryResult.noisyValue}</p>
              </div>
              <div className="p-3.5 rounded-2xl bg-emerald-50 dark:bg-emerald-950/50 border border-emerald-200 dark:border-emerald-800 text-center">
                <p className="text-xs text-emerald-700 dark:text-emerald-300">Perturbation Noise</p>
                <p className="font-mono-num text-xl font-bold text-emerald-600 dark:text-emerald-400 mt-0.5">{queryResult.noiseAdded}</p>
              </div>
              <div className="p-3.5 rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 text-center">
                <p className="text-xs text-amber-700 dark:text-amber-300">Latency</p>
                <p className="font-mono-num text-xl font-bold text-amber-700 dark:text-amber-300 mt-0.5">{queryResult.executionTimeMs} ms</p>
              </div>
            </div>
          )}
        </section>
      </div>

      {/* Membership Inference Attack (MIA) Trade-Off Chart */}
      <section className="bg-white/90 dark:bg-slate-900/90 backdrop-blur-md rounded-3xl border border-slate-200 dark:border-slate-800 p-6 shadow-md">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
          <div>
            <h3 className="text-base font-bold text-[#1F3864] dark:text-white flex items-center gap-2">
              <ShieldAlert className="w-4 h-4 text-rose-500" /> Membership Inference Attack (MIA) Simulation (1,000 Observations)
            </h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Empirical shadow-model defense verification across &epsilon; (Baseline without DP: 73.0% attack accuracy)
            </p>
          </div>
          <div className="flex items-center gap-2">
            <select
              value={miaEpsilon}
              onChange={(e) => setMiaEpsilon(parseFloat(e.target.value))}
              className="rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 px-3 py-2 text-sm font-mono-num"
            >
              <option value={0.1}>ε = 0.1</option>
              <option value={0.5}>ε = 0.5</option>
              <option value={1.0}>ε = 1.0</option>
              <option value={2.0}>ε = 2.0</option>
              <option value={5.0}>ε = 5.0</option>
            </select>
            <button
              type="button"
              onClick={() => runMiaSimulation(miaEpsilon)}
              disabled={miaLoading}
              className="btn-fun px-4 py-2 rounded-xl bg-gradient-to-r from-emerald-500 to-teal-500 text-white text-sm font-semibold shadow-md shadow-emerald-500/20 cursor-pointer"
            >
              {miaLoading ? 'Simulating...' : 'Run MIA Test'}
            </button>
          </div>
        </div>

        {miaResult && miaChartData && (
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-center">
            <div className="lg:col-span-2 h-72">
              <Line
                data={miaChartData}
                options={{
                  responsive: true,
                  maintainAspectRatio: false,
                  plugins: { legend: { labels: { color: chartTextColor } } },
                  scales: {
                    x: { ticks: { color: chartTextColor }, grid: { color: chartGridColor } },
                    y: { min: 40, max: 100, ticks: { color: chartTextColor }, grid: { color: chartGridColor } },
                  },
                }}
              />
            </div>
            <div className="space-y-3 bg-gradient-to-br from-slate-50 to-indigo-50/50 dark:from-slate-800 dark:to-indigo-950/30 p-5 rounded-2xl border border-slate-200 dark:border-slate-700">
              <p className="text-xs font-bold uppercase text-indigo-600 dark:text-cyan-300 font-mono-num">
                Selected &epsilon; = {miaResult.targetEpsilon}
              </p>
              <div className="flex justify-between text-sm">
                <span className="text-slate-600 dark:text-slate-300">Baseline (No DP):</span>
                <span className="font-mono-num font-bold text-rose-600 dark:text-rose-400">73.0%</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-slate-600 dark:text-slate-300">DP Attack Accuracy:</span>
                <span className="font-mono-num font-bold text-indigo-600 dark:text-cyan-300">{miaResult.attackAccuracy}</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-slate-600 dark:text-slate-300">Query Utility:</span>
                <span className="font-mono-num font-bold text-emerald-700 dark:text-emerald-400">{miaResult.queryAccuracyPct}%</span>
              </div>
              <p className="text-xs text-slate-500 dark:text-slate-400 pt-2 border-t border-slate-200 dark:border-slate-700">
                Lower attack accuracy (~50% random baseline) proves individual records cannot be inferred.
              </p>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
