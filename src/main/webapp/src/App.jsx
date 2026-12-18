import { useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import AuthPage from './pages/AuthPage';
import Layout from './components/Layout';
import PrivacyRedaction from './pages/PrivacyRedaction';
import DpAnalyticsAndMia from './pages/DpAnalyticsAndMia';
import DataAndConsent from './pages/DataAndConsent';
import AuditAndPdf from './pages/AuditAndPdf';

function AppShell() {
  const { user, loading } = useAuth();
  const [activeTab, setActiveTab] = useState('redaction');

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 text-sm text-slate-600 dark:text-slate-300">
        Initializing AI Privacy Assistant...
      </div>
    );
  }

  if (!user) {
    return <AuthPage />;
  }

  return (
    <Layout activeTab={activeTab} setActiveTab={setActiveTab}>
      {activeTab === 'redaction' && <PrivacyRedaction />}
      {activeTab === 'analytics' && <DpAnalyticsAndMia />}
      {activeTab === 'governance' && <DataAndConsent />}
      {activeTab === 'audit' && <AuditAndPdf />}
    </Layout>
  );
}

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <AppShell />
      </AuthProvider>
    </ThemeProvider>
  );
}
