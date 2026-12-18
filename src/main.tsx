import {createRoot} from 'react-dom/client';
import {registerSW} from 'virtual:pwa-register';
import App from './App.tsx';
import './index.css';

if (typeof window !== 'undefined') {
  registerSW({
    immediate: true,
    onOfflineReady() {
      try {
        localStorage.setItem('zer0_pwa_offline_ready', new Date().toISOString());
      } catch {}
    },
  });

  // Pre-cache Android Studio project source files for offline ZIP downloads
  if (navigator.onLine) {
    fetch('/api/project-files')
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (data && Array.isArray(data.files) && data.files.length > 0) {
          try {
            localStorage.setItem('zer0_cached_project_files', JSON.stringify(data.files));
          } catch {}
        }
      })
      .catch(() => {});
  }
}

createRoot(document.getElementById('root')!).render(<App />);
