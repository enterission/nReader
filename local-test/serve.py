"""Local, read-only API test. The key is kept in this process, never in the browser."""
import getpass, hmac, json, os, re, secrets, threading, time, urllib.error, urllib.parse, urllib.request, warnings, webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

BASE = "https://nhentai.net"
PORT = 8765
SORT = {"today":"popular-today","weekly":"popular-week","monthly":"popular-month","alltime":"popular","latest":"date"}
TOKEN = secrets.token_urlsafe(24)
ENTRY = Path(__file__).resolve().parent
KEY = ""
AGENT = "nReader-local-test/0.11 (local development)"
LOCK = threading.Lock()
BACKOFF = 0.0

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None
OPENER = urllib.request.build_opener(NoRedirect)

class UpstreamError(Exception):
    def __init__(self, status, message):
        self.status, self.message = status, message
        super().__init__(message)

def upstream(path, params=None, payload=None, authenticated=True):
    global BACKOFF
    headers={"Accept":"application/json","User-Agent":AGENT}
    if authenticated: headers["Authorization"]="Key "+KEY
    body=None
    if payload is not None:
        body=json.dumps(payload).encode()
        headers["Content-Type"]="application/json"
    url=BASE+path+("?" + urllib.parse.urlencode(params) if params else "")
    with LOCK:
        if time.monotonic() < BACKOFF:
            raise UpstreamError(429,"Rate limit reached. Wait before trying again.")
        try:
            req=urllib.request.Request(url,data=body,headers=headers)
            with OPENER.open(req,timeout=25) as res:
                if "json" not in res.headers.get("Content-Type","").lower():
                    raise UpstreamError(502,"API returned something other than JSON.")
                raw=res.read(8*1024*1024+1)
                if len(raw)>8*1024*1024:
                    raise UpstreamError(502,"API response was too large.")
                return json.loads(raw)
        except urllib.error.HTTPError as e:
            status=e.code
            if status==429:
                try: delay=max(30,min(3600,int(e.headers.get("Retry-After","60"))))
                except ValueError: delay=60
                BACKOFF=time.monotonic()+delay
                raise UpstreamError(429,"Rate limit reached. Wait before retrying.")
            if status in (401,403):
                raise UpstreamError(status,"API denied access. Check your API key and account permissions.")
            if status in (301,302,303,307,308):
                raise UpstreamError(502,"Unexpected redirect; no credentials forwarded.")
            if status==422: raise UpstreamError(status,"API did not accept this query.")
            raise UpstreamError(status if 400<=status<=599 else 502,"API returned HTTP "+str(status)+".")
        except (OSError,ValueError) as e:
            raise UpstreamError(502,"Could not connect to the API or decode its response.") from e

class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args):
        pass # avoid logging searches or authorization information
    def reply(self, status, data, mime="application/json; charset=utf-8", nonce=None):
        body=data if isinstance(data,bytes) else json.dumps(data,ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type",mime)
        self.send_header("Cache-Control","no-store")
        self.send_header("X-Content-Type-Options","nosniff")
        self.send_header("Referrer-Policy","no-referrer")
        script_policy=f"'nonce-{nonce}'" if nonce else "'none'"
        self.send_header("Content-Security-Policy",f"default-src 'none'; img-src 'self' https: data:; style-src 'self' 'unsafe-inline'; script-src {script_policy}; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'; object-src 'none'")
        self.send_header("X-Frame-Options","DENY")
        self.send_header("Cross-Origin-Resource-Policy","same-origin")
        self.send_header("Content-Length",str(len(body)))
        self.end_headers()
        self.wfile.write(body)
    def local(self):
        return self.headers.get("Host") in (f"127.0.0.1:{PORT}",f"localhost:{PORT}")
    def do_GET(self):
        if not self.local(): return self.reply(403,{"error":"Local access only."})
        u=urllib.parse.urlsplit(self.path)
        q=urllib.parse.parse_qs(u.query)
        param=lambda k,d="":q.get(k,[d])[0]
        if u.path=="/":
            nonce=secrets.token_urlsafe(24)
            source=(ENTRY/"live.html").read_text(encoding="utf-8").replace("__LOCAL_SESSION__",TOKEN)
            source=source.replace("<script>",f'<script nonce="{nonce}">',1)
            return self.reply(200,source.encode(),"text/html; charset=utf-8",nonce=nonce)
        # A malicious webpage must not be able to use the localhost API bridge.
        origin=self.headers.get("Origin")
        if self.headers.get("Sec-Fetch-Site") in ("cross-site","same-site") or (origin and origin!=f"http://{self.headers.get('Host')}"):
            return self.reply(403,{"error":"Same-origin local access only."})
        provided=self.headers.get("X-Local-Session","").encode("utf-8")
        if not hmac.compare_digest(provided,TOKEN.encode("ascii")):
            return self.reply(403,{"error":"Open the local app again."})
        try:
            if u.path=="/local/cdn":
                data=upstream("/api/v2/cdn",authenticated=False)
            elif u.path=="/local/browse":
                feed=param("feed","today")
                if feed not in SORT: raise UpstreamError(400,"Unknown sort.")
                page=max(1,int(param("page","1")))
                query=param("query").strip()[:1200]
                if not query and feed=="today":
                    result=upstream("/api/v2/galleries/popular")
                    data={"result":result,"num_pages":1}
                elif not query and feed=="latest":
                    data=upstream("/api/v2/galleries",{"page":page,"per_page":25})
                else:
                    data=upstream("/api/v2/search",{"query":query or "pages:>0","sort":SORT[feed],"page":page})
            elif re.fullmatch(r"/local/gallery/[1-9][0-9]*",u.path):
                data=upstream("/api/v2/galleries/"+u.path.rsplit("/",1)[1])
            elif u.path=="/local/tags":
                query=param("q").strip()[:100]
                sort=param("sort","popular")
                if sort not in ("popular","name"): raise UpstreamError(400,"Unknown tag sort.")
                page=max(1,int(param("page","1")))
                if query:
                    result=upstream("/api/v2/tags/search",payload={"query":query,"limit":50},authenticated=False)
                    data={"result":result,"num_pages":1,"prefix_limited":len(result)>=50}
                else:
                    response=upstream("/api/v2/tags/tag",{"sort":sort,"page":page,"per_page":40},authenticated=False)
                    data={"result":response.get("result",[]),"num_pages":max(1,int(response.get("num_pages",1))),"prefix_limited":False}
            else:
                return self.reply(404,{"error":"Unknown endpoint."})
            self.reply(200,data)
        except UpstreamError as e: self.reply(e.status,{"error":e.message})
        except (ValueError,TypeError,KeyError): self.reply(400,{"error":"Invalid request."})

def main():
    global KEY,AGENT
    print("nReader – legacy local API diagnostic")
    print("An API key is required for live browsing.")
    print("1. Sign in on the official content provider website.")
    print("2. Open your account API settings and create or copy your authorized key.")
    print("3. Paste it at the hidden prompt below. Never enter your password or share the key.")
    print("Without a key, use ../docs/preview/preview.html for the offline demo.")
    # Do not allow getpass's fallback that can echo credentials in unsupported terminals.
    try:
        with warnings.catch_warnings():
            warnings.simplefilter("error",getpass.GetPassWarning)
            KEY=getpass.getpass("API key (hidden): ").strip()
    except getpass.GetPassWarning:
        raise SystemExit("Secure input is unavailable. Open a real terminal and try again.")
    if not KEY or len(KEY)>2048 or not all(33<=ord(c)<=126 for c in KEY): raise SystemExit("Missing or invalid API key. Create/copy your key in account API settings, then restart; or open ../docs/preview/preview.html.")
    contact=input("Contact or project URL for User-Agent (optional): ").strip()
    contact="".join(c for c in contact if 32<=ord(c)<=126)[:160]
    if contact: AGENT=f"nReader-local-test/0.11 ({contact})"
    server=ThreadingHTTPServer(("127.0.0.1",PORT),Handler)
    url=f"http://127.0.0.1:{PORT}"
    print("Open:",url," | Ctrl+C to stop. Key stays in memory.")
    webbrowser.open(url)
    try: server.serve_forever()
    except KeyboardInterrupt: pass
    finally: server.server_close();KEY=""
if __name__=="__main__":main()
