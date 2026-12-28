import json, threading, unittest, urllib.error, urllib.request
from unittest.mock import patch
import serve

class LocalRouterTest(unittest.TestCase):
    def setUp(self):
        self.server=serve.ThreadingHTTPServer(("127.0.0.1",0),serve.Handler)
        self.old_port=serve.PORT;serve.PORT=self.server.server_port
        self.url="http://127.0.0.1:"+str(serve.PORT)
        self.thread=threading.Thread(target=self.server.serve_forever,daemon=True);self.thread.start()
        self.calls=[]
        def stub(path,params=None,payload=None,authenticated=True):
            self.calls.append((path,params,payload,authenticated))
            if path.endswith("/popular"):return [{"id":1}]
            if path.endswith("/cdn"):return {"image_servers":["https://media.example.invalid"],"thumb_servers":["https://thumb.example.invalid"]}
            if "/tags" in path:return [{"id":8,"type":"tag","name":"fantasy","count":3}] if payload else {"result":[],"num_pages":3}
            return {"result":[],"num_pages":2}
        self.patch=patch.object(serve,"upstream",stub);self.patch.start()
    def tearDown(self):
        self.patch.stop();self.server.shutdown();self.server.server_close();serve.PORT=self.old_port
    def get(self,path,auth=True):
        h={"X-Local-Session":serve.TOKEN} if auth else {}
        with urllib.request.urlopen(urllib.request.Request(self.url+path,headers=h),timeout=3) as r:return json.loads(r.read())
    def test_content_security_policy_nonce_and_no_store(self):
        with urllib.request.urlopen(self.url+"/",timeout=3) as r:
            source=r.read().decode()
            policy=r.headers["Content-Security-Policy"]
            self.assertEqual(r.headers["Cache-Control"],"no-store")
            self.assertEqual(r.headers["X-Frame-Options"],"DENY")
            nonce=policy.split("script-src 'nonce-")[1].split("'")[0]
            self.assertIn(f'<script nonce="{nonce}">',source)
            self.assertNotIn("script-src 'self' 'unsafe-inline'",policy)
            self.assertNotIn("__LOCAL_SESSION__",source)
    def test_invalid_host_is_rejected(self):
        with self.assertRaises(urllib.error.HTTPError) as e:
            urllib.request.urlopen(urllib.request.Request(self.url+"/",headers={"Host":"untrusted.example"}),timeout=3)
        self.assertEqual(e.exception.code,403)
    def test_cross_site_rejected_even_with_valid_token(self):
        for extra in ({"Origin":"https://unrelated.example"},{"Sec-Fetch-Site":"cross-site"},{"Sec-Fetch-Site":"same-site"}):
            headers={"X-Local-Session":serve.TOKEN,**extra}
            with self.assertRaises(urllib.error.HTTPError) as e:
                urllib.request.urlopen(urllib.request.Request(self.url+"/local/cdn",headers=headers),timeout=3)
            self.assertEqual(e.exception.code,403)
        self.assertEqual(self.calls,[])
    def test_same_origin_valid_token_accepted(self):
        headers={"X-Local-Session":serve.TOKEN,"Origin":self.url,"Sec-Fetch-Site":"same-origin"}
        with urllib.request.urlopen(urllib.request.Request(self.url+"/local/cdn",headers=headers),timeout=3) as r:
            self.assertEqual(r.status,200)
            self.assertEqual(r.headers["Cross-Origin-Resource-Policy"],"same-origin")
        self.assertEqual(len(self.calls),1)
    def test_wrong_session_rejected(self):
        with self.assertRaises(urllib.error.HTTPError) as e:
            urllib.request.urlopen(urllib.request.Request(self.url+"/local/cdn",headers={"X-Local-Session":"wrong"}),timeout=3)
        self.assertEqual(e.exception.code,403)
        self.assertEqual(self.calls,[])
    def test_getpass_does_not_fall_back_to_visible_key_input(self):
        with patch.object(serve.getpass,"getpass",side_effect=serve.getpass.GetPassWarning):
            with self.assertRaisesRegex(SystemExit,"Secure input is unavailable"):
                serve.main()
        self.assertEqual(self.calls,[])
    def test_public_cdn(self):
        self.get("/local/cdn")
        self.assertEqual(self.calls[-1],("/api/v2/cdn",None,None,False))
    def test_today(self):
        self.assertEqual(self.get("/local/browse?feed=today"),{"result":[{"id":1}],"num_pages":1})
    def test_rankings_search(self):
        for tab,sort in (("weekly","popular-week"),("monthly","popular-month"),("alltime","popular")):
            self.get("/local/browse?feed="+tab+"&page=2")
            self.assertEqual(self.calls[-1],("/api/v2/search",{"query":"pages:>0","sort":sort,"page":2},None,True))
    def test_search_passthrough(self):
        self.get("/local/browse?feed=today&query=tag%3Afantasy")
        self.assertEqual(self.calls[-1][1]["query"],"tag:fantasy")
    def test_gallery(self):
        self.get("/local/gallery/123")
        self.assertEqual(self.calls[-1][0],"/api/v2/galleries/123")
    def test_tag_search(self):
        data=self.get("/local/tags?q=fan")
        self.assertEqual(data["num_pages"],1)
        self.assertFalse(data["prefix_limited"])
        self.assertEqual(self.calls[-1],("/api/v2/tags/search",None,{"query":"fan","limit":50},False))
    def test_tag_index_sort_and_paging(self):
        data=self.get("/local/tags?sort=name&page=3")
        self.assertEqual(data["num_pages"],3)
        self.assertEqual(self.calls[-1],("/api/v2/tags/tag",{"sort":"name","page":3,"per_page":40},None,False))
    def test_tag_index_rejects_invalid_sort(self):
        with self.assertRaises(urllib.error.HTTPError) as e:self.get("/local/tags?sort=invalid")
        self.assertEqual(e.exception.code,400)
    def test_requires_local_session(self):
        with self.assertRaises(urllib.error.HTTPError) as e:self.get("/local/browse",False)
        self.assertEqual(e.exception.code,403)
    def test_unknown_route(self):
        with self.assertRaises(urllib.error.HTTPError) as e:self.get("/local/user")
        self.assertEqual(e.exception.code,404)

if __name__=="__main__":unittest.main()
