"""Посредник для CI: Gradle спрашивает файлы у него, а он переспрашивает сервер Forge,
пока файл не придёт, и складывает полученное в ~/.forge-proxy. Только для сборки на GitHub."""
import http.server
import os
import time
import urllib.error
import urllib.request

FORGE = 'https://maven.minecraftforge.net/'
CENTRAL = 'https://repo1.maven.org/maven2/'
STORE = os.path.expanduser('~/.forge-proxy')
# net/jodah: версии 0.8.x есть только у Forge, на Maven Central лишь старые
FORGE_ONLY = ('net/minecraftforge/', 'cpw/', 'de/oceanlabs/', 'net/jodah/')
missing = set()


def fetch(url):
    request = urllib.request.Request(url, headers={'User-Agent': 'kosmoera-ci'})
    with urllib.request.urlopen(request, timeout=20) as response:
        return response.read()


def load(path):
    target = os.path.join(STORE, path)
    if os.path.isfile(target):
        with open(target, 'rb') as f:
            return 200, f.read()
    # Mojang-артефакты (net/minecraft/) на серверах не лежат: их делает сам ForgeGradle
    if path in missing or path.startswith('net/minecraft/'):
        return 404, b''
    forge_only = path.startswith(FORGE_ONLY)
    deadline = time.time() + 150  # дольше Gradle ждать незачем
    status = 503
    for source in ([FORGE] if forge_only else [CENTRAL, FORGE]):
        # «404» от Forge во время сбоя часто ложный, поэтому перепроверяем несколько раз
        not_found = 0
        for attempt in range(8 if forge_only else 2):
            if time.time() > deadline:
                break
            try:
                data = fetch(source + path)
                os.makedirs(os.path.dirname(target), exist_ok=True)
                with open(target + '.part', 'wb') as f:
                    f.write(data)
                os.replace(target + '.part', target)
                return 200, data
            except urllib.error.HTTPError as e:
                status = e.code
                print(e.code, source + path, flush=True)
                if e.code == 404:
                    not_found += 1
                    if source == CENTRAL or not_found >= 3:
                        break
            except Exception as e:
                status = 503
                print(type(e).__name__, source + path, flush=True)
            time.sleep(min(2 + 2 * attempt, 8))
        # необязательные .module, которых нет на Central, у Forge искать незачем
        if status == 404 and path.endswith('.module') and not forge_only:
            break
    if status == 404:
        missing.add(path)
    return status, b''


class Handler(http.server.BaseHTTPRequestHandler):
    def answer(self, body):
        path = self.path.split('?')[0].lstrip('/')
        if not path or '..' in path or path.endswith('/'):
            status, data = 404, b''
        else:
            status, data = load(path)
        self.send_response(status)
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        if body:
            self.wfile.write(data)

    def do_GET(self):
        self.answer(True)

    def do_HEAD(self):
        self.answer(False)

    def log_message(self, *args):
        pass


# старые списки версий могли прийти не из того источника
for folder, _, files in os.walk(os.path.join(STORE, 'net', 'jodah')):
    for name in files:
        if name.startswith('maven-metadata.xml'):
            os.remove(os.path.join(folder, name))

http.server.ThreadingHTTPServer(('127.0.0.1', 8099), Handler).serve_forever()
