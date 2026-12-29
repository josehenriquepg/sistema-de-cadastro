import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawn, spawnSync } from 'node:child_process';
import { createInterface } from 'node:readline';
import { createServer } from 'node:net';
import { setTimeout as delay } from 'node:timers/promises';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const frontend = path.join(root, 'frontend');
const windows = process.platform === 'win32';
const children = new Set();
let env = { ...process.env };
let stopping = false;
let ownsDatabase = false;
let databaseChecked = false;
let localPostgres;
let cleanup;

function log(name, message) {
  const prefix = { backend: 'BACK', frontend: 'FRONT', banco: 'DB', java: 'JAVA', petshop: 'PETSHOP' }[name] || name;
  console.log(`[${prefix}] ${message}`);
}

function loadEnvironment() {
  const file = path.join(root, '.env');
  if (!fs.existsSync(file)) {
    fs.copyFileSync(path.join(root, '.env.example'), file, fs.constants.COPYFILE_EXCL);
    throw new Error('.env criado a partir de .env.example. Preencha DB_PASSWORD, JWT_SECRET e ADMIN_* conforme o README e execute novamente.');
  }
  fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, '').split(/\r?\n/).forEach((line, index) => {
    if (!line.trim() || line.trimStart().startsWith('#')) return;
    const match = line.match(/^([A-Z][A-Z0-9_]*)=(.*)$/);
    if (!match) throw new Error(`Formato inválido no .env, linha ${index + 1}. Use CHAVE=valor.`);
    let value = match[2];
    if (value.length >= 2 && ['"', "'"].includes(value[0]) && value.at(-1) === value[0]) value = value.slice(1, -1);
    // Valores são literais: não executa comandos nem expande $ ou referências.
    env[match[1]] = value;
  });
  const missing = ['DB_USER', 'DB_PASSWORD', 'JWT_SECRET'].filter(key => !env[key]?.trim());
  if (missing.length) throw new Error(`Preencha no .env: ${missing.join(', ')}.`);
  if (env.SERVER_PORT && env.SERVER_PORT !== '8080') {
    throw new Error('A inicialização unificada usa a porta 8080. Remova SERVER_PORT do .env ou defina 8080.');
  }
  if (env.JAVA21_HOME) env.JAVA_HOME = env.JAVA21_HOME;
  if (env.JAVA_HOME) {
    const pathKey = Object.keys(env).find(key => key.toLowerCase() === 'path') || 'PATH';
    env[pathKey] = path.join(env.JAVA_HOME, 'bin') + path.delimiter + (env[pathKey] || '');
  }
}

function frontendEnvironment() {
  const client = { ...env };
  // Segredos do servidor não são necessários ao npm/Vite.
  for (const key of Object.keys(client)) {
    if (/^(DB_|ADMIN_|JWT_|SPRING_|PETSHOP_)|PASSWORD|SECRET|TOKEN|PRIVATE_KEY|API_KEY/i.test(key)) delete client[key];
  }
  return client;
}

function launch(name, command, args, options = {}) {
  if (stopping) throw new Error('Inicialização interrompida.');
  const child = spawn(command, args, {
    cwd: options.cwd || root, env: options.env || env,
    stdio: ['ignore', 'pipe', 'pipe'], windowsHide: true,
    // No Unix, cada processo tem um grupo próprio para encerrar seus descendentes.
    detached: !windows,
  });
  const entry = { child, name };
  children.add(entry);
  let output = '';
  for (const stream of [child.stdout, child.stderr]) {
    const lines = createInterface({ input: stream });
    lines.on('line', line => { if (options.quiet) output += line + '\n'; else log(name, line); });
  }
  entry.done = new Promise((resolve, reject) => {
    child.once('error', error => reject(new Error(`${name}: não foi possível iniciar (${error.code || 'erro'}). Confira os pré-requisitos no README.`)));
    child.once('close', (code, signal) => {
      children.delete(entry);
      if (code === 0) resolve(output);
      else reject(new Error(`${name}: processo encerrado (${signal || code}). Confira os logs acima.`));
    });
  });
  // Impede rejeições sem tratamento enquanto outra etapa está sendo executada.
  entry.done.catch(() => {});
  return entry;
}

async function run(name, command, args, options) {
  return launch(name, command, args, options).done;
}

function npm(args, options = {}) {
  // Argumentos são constantes internas, nunca valores do .env ou dados do usuário.
  return windows
    ? launch('frontend', 'cmd.exe', ['/d', '/s', '/c', 'npm.cmd ' + args.join(' ')], { ...options, cwd: frontend, env: frontendEnvironment() })
    : launch('frontend', 'npm', args, { ...options, cwd: frontend, env: frontendEnvironment() });
}

function monitor(entry) {
  entry.done.then(() => {
    if (!stopping) { log(entry.name, 'O serviço encerrou; finalizando o restante.'); void stop(1); }
  }, error => { if (!stopping) { log(entry.name, error.message); void stop(1); } });
}

function checkPort(port, host) {
  return new Promise((resolve, reject) => {
    const server = createServer();
    server.once('error', () => reject(new Error(`Porta ${port} indisponível em ${host}. Encerre a instância anterior.`)));
    server.listen({ port, host, exclusive: true }, () => server.close(resolve));
  });
}

async function waitReady(name, url, timeoutMs) {
  const deadline = Date.now() + timeoutMs;
  while (!stopping && Date.now() < deadline) {
    try {
      const response = await fetch(url, { signal: AbortSignal.timeout(2500) });
      const body = await response.text();
      if (response.ok && (name !== 'backend' || JSON.parse(body).status === 'UP')) return;
    } catch { /* O processo ainda está iniciando. */ }
    await delay(700);
  }
  if (!stopping) throw new Error(`${name}: tempo de inicialização excedido. Confira os logs e as variáveis do .env.`);
}

function system(command, args) {
  return new Promise(resolve => {
    const child = spawn(command, args, { cwd: root, env, stdio: 'ignore', windowsHide: true });
    const timer = setTimeout(() => { child.kill(); resolve(false); }, 15000);
    child.once('error', () => { clearTimeout(timer); resolve(false); });
    child.once('close', code => { clearTimeout(timer); resolve(code === 0); });
  });
}

async function localDatabase() {
  const bin = env.PG_BIN || 'C:/Program Files/PostgreSQL/16/bin';
  const executable = name => path.join(bin, name + (windows ? '.exe' : ''));
  if (!fs.existsSync(executable('initdb')) || !fs.existsSync(executable('pg_ctl'))) {
    throw new Error('Docker indisponível. Instale PostgreSQL ou configure PG_BIN com o diretório bin.');
  }
  const directory = path.join(root, '.local', 'postgres');
  fs.mkdirSync(path.dirname(directory), { recursive: true });
  const runPg = (name, args, extra = {}) => {
    const result = spawnSync(executable(name), args, { env: { ...env, ...extra }, encoding: 'utf8', windowsHide: true,
      ...(name === 'pg_ctl' ? { stdio: 'ignore' } : {}), timeout: 120000 });
    if (result.status !== 0) throw new Error(`${name}: ${result.stderr || result.error?.message || 'falha ao executar'}`);
    return result.stdout;
  };
  if (!fs.existsSync(path.join(directory, 'PG_VERSION'))) {
    const passwordFile = path.join(root, '.local', `pg-password-${process.pid}`);
    fs.writeFileSync(passwordFile, env.DB_PASSWORD + '\n', { flag: 'wx', mode: 0o600 });
    try { runPg('initdb', ['-D', directory, '-U', env.DB_USER, '--auth=scram-sha-256', '--encoding=UTF8', '--pwfile=' + passwordFile]); }
    finally { fs.unlinkSync(passwordFile); }
  }
  const port = 55432;
  const status = spawnSync(executable('pg_ctl'), ['-D', directory, 'status'], { windowsHide: true });
  if (status.status !== 0) {
    await checkPort(port, '127.0.0.1');
    runPg('pg_ctl', ['-D', directory, '-l', path.join(root, '.local', 'postgres.log'), '-o', `-h 127.0.0.1 -p ${port}`, '-w', 'start']);
    localPostgres = { executable, directory };
  }
  const credentials = { PGPASSWORD: env.DB_PASSWORD };
  const databases = runPg('psql', ['-h', '127.0.0.1', '-p', String(port), '-U', env.DB_USER, '-d', 'postgres', '-tAc', "SELECT 1 FROM pg_database WHERE datname = 'petshop'"], credentials);
  if (databases.trim() !== '1') runPg('createdb', ['-h', '127.0.0.1', '-p', String(port), '-U', env.DB_USER, 'petshop'], credentials);
  env.DB_URL = `jdbc:postgresql://127.0.0.1:${port}/petshop`;
  log('banco', `PostgreSQL local disponível na porta ${port}.`);
}

function signalGroup(entry, signal) {
  if (!entry.child.pid) return;
  try { process.kill(-entry.child.pid, signal); } catch { /* Já encerrou. */ }
}

function stop(code) {
  if (cleanup) return cleanup;
  stopping = true;
  cleanup = (async () => {
    log('petshop', 'Encerrando os serviços…');
    const active = [...children];
    if (!windows) active.forEach(entry => signalGroup(entry, 'SIGTERM'));
    // Ctrl+C é propagado pelo console do Windows. Dá tempo ao Spring/Vite para fechar.
    await Promise.race([Promise.allSettled(active.map(entry => entry.done)), delay(windows ? 5000 : 10000)]);
    for (const entry of active) {
      if (!entry.child.pid) continue;
      if (windows) {
        // Encerra somente a árvore criada por este inicializador, incluindo Maven/Java/Vite.
        await system('taskkill.exe', ['/PID', String(entry.child.pid), '/T', '/F']);
      } else signalGroup(entry, 'SIGKILL');
    }
    if (localPostgres) {
      const result = spawnSync(localPostgres.executable('pg_ctl'), ['-D', localPostgres.directory, '-m', 'fast', '-w', 'stop'], { windowsHide: true });
      if (result.status !== 0) { log('banco', 'Não foi possível parar o PostgreSQL local.'); code = 1; }
    }
    if (ownsDatabase) {
      log('banco', 'Parando PostgreSQL; os dados do volume serão preservados.');
      if (!await system('docker', ['compose', 'stop', '--timeout', '10', 'postgres'])) {
        log('banco', 'Não foi possível parar automaticamente. Use: docker compose stop postgres');
        code = 1;
      }
    } else if (databaseChecked) log('banco', 'Banco que já estava em execução foi mantido.');
    process.exit(code);
  })();
  return cleanup;
}

process.on('SIGINT', () => { void stop(0); });
process.on('SIGTERM', () => { void stop(0); });
process.on('SIGHUP', () => { void stop(0); });

async function main() {
  const [major, minor] = process.versions.node.split('.').map(Number);
  if (major < 22 || (major === 22 && minor < 12)) throw new Error('Instale Node.js 22.12 ou superior.');
  loadEnvironment();
  await Promise.all([checkPort(8080, '127.0.0.1'), checkPort(5173, 'localhost')]);
  await run('java', 'java', ['-version']);
  const docker = spawnSync('docker', ['info'], { stdio: 'ignore', windowsHide: true, timeout: 10000 });
  if (docker.status !== 0) {
    log('banco', 'Docker indisponível. Usando PostgreSQL local isolado.');
    await localDatabase();
  } else {
  const running = await run('banco', 'docker', ['compose', 'ps', '--status', 'running', '--quiet', 'postgres'], { quiet: true });
  databaseChecked = true;
  ownsDatabase = running.trim() === '';
  log('banco', 'Iniciando PostgreSQL e aguardando ficar saudável…');
  await run('banco', 'docker', ['compose', 'up', '-d', '--wait']);
  }
  if (!fs.existsSync(path.join(frontend, 'node_modules', 'vite', 'bin', 'vite.js'))) {
    log('frontend', 'Instalando dependências…');
    await npm(['install']).done;
  }
  const backend = windows
    ? launch('backend', 'cmd.exe', ['/d', '/s', '/c', 'mvnw.cmd spring-boot:run'])
    : launch('backend', 'sh', ['mvnw', 'spring-boot:run']);
  monitor(backend);
  const client = npm(['run', 'dev', '--', '--host', 'localhost', '--port', '5173', '--strictPort']);
  monitor(client);
  log('petshop', 'Aguardando backend e frontend. Na primeira execução o Maven pode baixar dependências.');
  await Promise.all([
    waitReady('backend', 'http://127.0.0.1:8080/actuator/health', 300000),
    waitReady('frontend', 'http://localhost:5173', 120000),
  ]);
  if (stopping) return;
  log('petshop', 'Pronto!');
  log('petshop', 'Frontend: http://localhost:5173');
  log('petshop', 'Swagger:  http://localhost:8080/swagger-ui/index.html');
  log('petshop', 'Pressione Ctrl+C para encerrar.');
}

main().catch(error => {
  if (!stopping) { log('petshop', error.message); void stop(1); }
});
