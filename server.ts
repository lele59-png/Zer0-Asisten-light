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

function getStandaloneWorkflowYaml(): string {
  return `name: Build Zer0 Smart Voice APK

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build-apk:
    name: Build Android APK (Debug & Release)
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'

      - name: Setup Android SDK
        uses: android-actions/setup-android@v3

      - name: Install Android NDK and CMake
        run: sdkmanager "ndk;26.3.11579264" "cmake;3.22.1"

      - name: Setup Gradle 8.10.2
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.10.2'

      - name: Download Bundled SmolLM2-135M-Instruct Q4_K_M GGUF Model
        run: |
          mkdir -p app/src/main/assets/models
          curl -fL --retry 3 -o app/src/main/assets/models/smollm2-135m-instruct-q4_k_m.gguf \\
            "https://huggingface.co/bartowski/SmolLM2-135M-Instruct-GGUF/resolve/main/SmolLM2-135M-Instruct-Q4_K_M.gguf"

      - name: Run Unit Tests
        run: gradle testDebugUnitTest --no-daemon

      - name: Build Debug APK
        run: gradle assembleDebug --no-daemon

      - name: Build Release APK (Unsigned)
        run: gradle assembleRelease --no-daemon

      - name: Upload Debug APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: Zer0-Smart-Voice-Debug-APK
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error

      - name: Upload Release Unsigned APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: Zer0-Smart-Voice-Release-Unsigned-APK
          path: app/build/outputs/apk/release/app-release-unsigned.apk
          if-no-files-found: ignore
`;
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
      // Include standalone root GitHub Actions workflow so extracting into a new GitHub repo works immediately
      zip.file('.github/workflows/build-apk.yml', getStandaloneWorkflowYaml());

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
