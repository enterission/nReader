#!/usr/bin/env python3
"""Query OSV for resolved Maven modules; reports matches, not exploitability.
Only Maven coordinates leave CI. No project source, user data, or signing credentials."""
import argparse, json, pathlib, time, urllib.request, urllib.error

URL = "https://api.osv.dev/v1/querybatch"
def query_batch(queries):
    body = json.dumps({"queries": queries}).encode()
    req = urllib.request.Request(URL, data=body, headers={"Content-Type":"application/json","Accept":"application/json"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=45) as response:
                if response.geturl() != URL:
                    raise ValueError("Unexpected OSV redirect")
                raw = response.read(4 * 1024 * 1024 + 1)
                if len(raw) > 4 * 1024 * 1024:
                    raise ValueError("OSV response too large")
                result = json.loads(raw)["results"]
                if not isinstance(result,list) or len(result) != len(queries) or not all(isinstance(x,dict) for x in result):
                    raise ValueError("Invalid OSV response")
                return result
        except (urllib.error.URLError, TimeoutError):
            if attempt == 2: raise
            time.sleep(2 ** attempt)

def scan(inventory, request=query_batch):
    entries = {}
    for scope in ("runtime","build"):
        rows = inventory[scope]
        if not isinstance(rows,list) or not rows: raise ValueError(f"Empty {scope} graph")
        for row in rows:
            key = (row["group"] + ":" + row["name"], row["version"])
            if not all(isinstance(x,str) and 0 < len(x) <= 256 and not any(c.isspace() for c in x) for x in key):
                raise ValueError("Invalid dependency coordinate")
            entries.setdefault(key,set()).add(scope)
    if len(entries)>5000: raise ValueError("Inventory exceeds bound")
    findings = []
    keys = list(entries)
    for offset in range(0,len(keys),100):
        part = keys[offset:offset+100]
        pending = [(key,{"package":{"name":key[0],"ecosystem":"Maven"},"version":key[1]}) for key in part]
        seen = set()
        for _ in range(20):
            if not pending: break
            results = request([q for _,q in pending])
            if len(results)!=len(pending): raise ValueError("Invalid response length")
            more = []
            for (key,q), result in zip(pending,results):
                vulns=result.get("vulns",[])
                if not isinstance(vulns,list): raise ValueError("Invalid vulnerability list")
                for v in vulns:
                    vid=v["id"]
                    if not isinstance(vid,str) or not vid or len(vid)>128: raise ValueError("Invalid vulnerability ID")
                    if (key,vid) not in seen:
                        seen.add((key,vid));findings.append({"package":key[0],"version":key[1],"scopes":sorted(entries[key]),"id":vid})
                token=result.get("next_page_token")
                if token:
                    if not isinstance(token,str) or token==q.get("page_token"): raise ValueError("Invalid pagination token")
                    more.append((key,{**q,"page_token":token}))
            pending=more
        if pending: raise ValueError("OSV pagination exceeded bound")
    return {"status":"complete","modules":len(entries),"findings":findings}

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("directory",type=pathlib.Path)
    parser.add_argument("--release-gate",action="store_true",help="Fail on runtime matches or incomplete scan")
    args=parser.parse_args()
    target=args.directory/"osv-report.json"
    try:
        inventory=json.loads((args.directory/"resolved-inventory.json").read_text())
        report=scan(inventory)
    except Exception as exc:
        report={"status":"incomplete","error":type(exc).__name__,"findings":[]}
    target.write_text(json.dumps(report,indent=2)+"\n")
    if report["status"]!="complete":
        print("::warning::Dependency scan incomplete. Do not treat as a clean report.")
        return 2 if args.release_gate else 0
    runtime=sum("runtime" in f["scopes"] for f in report["findings"])
    build=sum("build" in f["scopes"] for f in report["findings"])
    print(f"OSV checked {report['modules']} resolved Maven versions. Runtime matches: {runtime}; build matches: {build}. See osv-report.json.")
    if runtime or build:
        print("::warning::Known advisory matches require review before distribution.")
    return 1 if args.release_gate and runtime else 0
if __name__=="__main__":
    raise SystemExit(main())
