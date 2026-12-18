import express from 'express';
import fs from 'fs';
import path from 'path';
import JSZip from 'jszip';
import { createServer as createViteServer } from 'vite';

const PORT = 3000;
const ROOT_DIR = process.cwd();
const ANDROID_DIR = path.join(ROOT_DIR, 'zer0-smart-voice-android');
const WORKFLOW_PATH = path.join(ROOT_DIR, '.github', 'workflows', 'build-apk.yml');

interface ProjectFileEntry {
  path: string;
  name: string;
  category: string;
  size: number;
  content: string;
}

function collectFilesRecursively(dir: string, baseDir: string, out: ProjectFileEntry[]): void {
  if (!fs.existsSync(dir)) return;
  const entries = fs.readdirSync(dir, { withFileTypes: true });
  for (const entry of entries) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      collectFilesRecursively(fullPath, baseDir, out);
    } else if (entry.isFile()) {
      const relPath = path.relative(baseDir, fullPath).replace(/\\/g, '/');
      const content = fs.readFileSync(fullPath, 'utf-8');
      const category = categorizeFile(relPath);
      out.push({
        path: relPath,
        name: entry.name,
        category,
        size: Buffer.byteLength(content, 'utf-8'),
        content,
      });
    }
  }
}

function categorizeFile(relPath: string): string {
  if (relPath.startsWith('.github/')) return 'GitHub Actions';
  if (relPath.startsWith('esp32/')) return 'ESP32 Firmware';
  if (relPath.endsWith('.kts') || relPath.endsWith('.properties')) return 'Gradle & Build';
  if (relPath.includes('/src/test/')) return 'Unit Tests';
  if (relPath.endsWith('.kt')) return 'Kotlin Source';
  if (relPath.endsWith('.xml')) return 'Manifest & Resources';
  return 'Documentation';
}

async function startServer() {
  const app = express();

  app.get('/api/project-files', (_req, res) => {
    try {
      const files: ProjectFileEntry[] = [];
      collectFilesRecursively(ANDROID_DIR, ANDROID_DIR, files);
      if (fs.existsSync(WORKFLOW_PATH)) {
        const wfContent = fs.readFileSync(WORKFLOW_PATH, 'utf-8');
        files.unshift({
          path: '.github/workflows/build-apk.yml',
          name: 'build-apk.yml',
          category: 'GitHub Actions',
          size: Buffer.byteLength(wfContent, 'utf-8'),
          content: wfContent,
        });
      }
      files.sort((a, b) => a.path.localeCompare(b.path));
      res.json({ files });
    } catch (error) {
      res.status(500).json({ error: 'Failed to read Android Studio project files.' });
    }
  });

  app.get('/api/download-zip', async (_req, res) => {
    try {
      const zip = new JSZip();
      const files: ProjectFileEntry[] = [];
      collectFilesRecursively(ANDROID_DIR, ANDROID_DIR, files);

      for (const file of files) {
        zip.file(file.path, file.content);
      }
      if (fs.existsSync(WORKFLOW_PATH)) {
        zip.file('.github/workflows/build-apk.yml', fs.readFileSync(WORKFLOW_PATH, 'utf-8'));
      }

      const buffer = await zip.generateAsync({
        type: 'nodebuffer',
        compression: 'DEFLATE',
        compressionOptions: { level: 9 },
      });

      res.setHeader('Content-Type', 'application/zip');
      res.setHeader('Content-Disposition', 'attachment; filename="Zer0-Smart-Voice-Android-Studio.zip"');
      res.setHeader('Content-Length', buffer.length);
      res.send(buffer);
    } catch (error) {
      res.status(500).json({ error: 'Failed to generate project ZIP archive.' });
    }
  });

  app.get('/api/download-firmware', (_req, res) => {
    try {
      const inoPath = path.join(ANDROID_DIR, 'esp32', 'Zer0_Smart_Voice_ESP32.ino');
      if (!fs.existsSync(inoPath)) {
        res.status(404).json({ error: 'ESP32 firmware file not found.' });
        return;
      }
      const code = fs.readFileSync(inoPath, 'utf-8');
      res.setHeader('Content-Type', 'text/plain; charset=utf-8');
      res.setHeader('Content-Disposition', 'attachment; filename="Zer0_Smart_Voice_ESP32.ino"');
      res.send(code);
    } catch (error) {
      res.status(500).json({ error: 'Failed to serve ESP32 firmware file.' });
    }
  });

  if (process.env.NODE_ENV === 'production') {
    const distDir = path.join(ROOT_DIR, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  } else {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Zer0 Smart Voice Studio running on http://localhost:${PORT}`);
  });
}

startServer();
