import importlib.util
from pathlib import Path
spec=importlib.util.spec_from_file_location("audit",Path(__file__).resolve().parents[1]/"scripts/audit-dependencies.py")
audit=importlib.util.module_from_spec(spec);spec.loader.exec_module(audit)
module={"group":"example","name":"dep","version":"1.0"}
calls=[]
def response(q):
    calls.append(q)
    return [{"vulns":[{"id":"TEST-2"}]} if "page_token" in item else {"vulns":[{"id":"TEST-1"}],"next_page_token":"next"} for item in q]
result=audit.scan({"runtime":[module],"build":[module]},response)
assert result["modules"]==1 and len(result["findings"])==2 and len(calls)==2
assert result["findings"][0]["scopes"]==["build","runtime"]
try:
    audit.scan({"runtime":[],"build":[module]},response)
except ValueError: pass
else: raise AssertionError("Empty graph accepted")
print("PASS: dependency deduplication, scope, pagination and incomplete graph rejection")
