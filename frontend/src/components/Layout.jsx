import { ShieldCheck, LogOut, FileText, BarChart3, Database, ScrollText, Sun, Moon } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import FloatingAiAssistant from './FloatingAiAssistant';

const TABS = [
  { id: 'redaction', label: 'Privacy Redaction', icon: FileText },
  { id: 'analytics', label: 'DP Analytics & MIA', icon: BarChart3 },
  { id: 'governance', label: 'Data & Consent', icon: Database },
  { id: 'audit', label: 'Audit & PDF', icon: ScrollText },
];

export default function Layout({ activeTab, setActiveTab, children }) {
  const { user, logout } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const budgetPct = user
    ? Math.min(100, Math.round((user.remainingEpsilon / Math.max(0.1, user.maxEpsilonBudget)) * 100))
    : 100;

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-indigo-50/40 to-teal-50/50 dark:from-[#060919] dark:via-slate-950 dark:to-indigo-950/30 flex flex-col transition-colors duration-300">
      <header className="sticky top-0 z-30 bg-gradient-to-r from-[#1F3864] via-[#274690] to-[#0f766e] dark:from-slate-950 dark:via-[#111c38] dark:to-teal-950/90 text-white shadow-lg shadow-indigo-950/15 border-b border-white/10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-white/15 backdrop-blur-sm border border-white/20 flex items-center justify-center shadow-inner animate-float-slow">
              <ShieldCheck className="w-5 h-5 text-emerald-300" />
            </div>
            <div>
              <h1 className="text-sm sm:text-base font-bold leading-tight tracking-tight">AI Privacy Assistant</h1>
            </div>
          </div>

          <div className="flex items-center gap-3 sm:gap-4">
            <div className="hidden md:flex flex-col items-end text-xs">
              <span className="text-slate-100 font-medium">
                Remaining Budget:{' '}
                <strong className="font-mono-num text-emerald-300">
                  {Number(user?.remainingEpsilon ?? 0).toFixed(2)} &epsilon;
                </strong>
              </span>
              <div className="w-36 h-2 bg-white/15 rounded-full overflow-hidden mt-1 p-0.5">
                <div
                  className="h-full rounded-full bg-gradient-to-r from-emerald-400 via-teal-300 to-cyan-300 transition-all duration-500"
                  style={{ width: `${budgetPct}%` }}
                />
              </div>
            </div>

            <div className="text-right hidden sm:block">
              <p className="text-xs font-semibold">{user?.name}</p>
              <p className="text-[11px] text-cyan-100/75 font-mono-num">{user?.userCode} &middot; {user?.role}</p>
            </div>

            <button
              type="button"
              onClick={toggleTheme}
              aria-label={isDark ? 'Switch to Light Theme' : 'Switch to Dark Theme'}
              title={isDark ? 'Switch to Light Theme' : 'Switch to Dark Theme'}
              className="btn-fun inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white/15 hover:bg-white/25 border border-white/15 text-xs font-semibold cursor-pointer"
            >
              {isDark ? <Sun className="w-3.5 h-3.5 text-amber-300" /> : <Moon className="w-3.5 h-3.5 text-cyan-200" />}
              <span className="hidden sm:inline">{isDark ? 'Light' : 'Dark'}</span>
            </button>

            <button
              type="button"
              onClick={logout}
              className="btn-fun inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-rose-500/20 hover:bg-rose-500/35 border border-rose-300/25 text-xs font-semibold cursor-pointer"
            >
              <LogOut className="w-3.5 h-3.5" /> Logout
            </button>
          </div>
        </div>

        {/* Nav Tabs */}
        <nav className="bg-black/15 backdrop-blur-sm border-t border-white/10" aria-label="Main navigation">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex overflow-x-auto gap-2 py-2">
            {TABS.map((tab) => {
              const Icon = tab.icon;
              const active = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setActiveTab(tab.id)}
                  className={`btn-fun inline-flex items-center gap-2 px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold whitespace-nowrap cursor-pointer ${
                    active
                      ? 'bg-gradient-to-r from-emerald-400 to-teal-500 text-slate-950 shadow-md shadow-emerald-500/25'
                      : 'text-slate-100/85 hover:bg-white/15 hover:text-white'
                  }`}
                >
                  <Icon className={`w-4 h-4 ${active ? 'scale-110' : ''}`} />
                  {tab.label}
                </button>
              );
            })}
          </div>
        </nav>
      </header>

      <main key={activeTab} className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6 animate-fade-up">
        {children}
      </main>

      <FloatingAiAssistant />
    </div>
  );
}
