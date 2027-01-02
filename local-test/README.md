# nReader — legacy local API diagnostic

This is a development-only browser diagnostic originally created for the v0.11-era interface. It is not the current native Android app or a substitute for the signed APK.

## Windows

1. Install Python 3 and open this folder.
2. Run `Start-nReader.bat` (or `python serve.py` from a terminal).
3. Obtain your own authorized API key through the official content provider's account settings. Paste it into the hidden terminal prompt; never enter your account password.
4. The diagnostic opens at `http://127.0.0.1:8765`. Optional contact information is used only in the API User-Agent.
5. Stop with Ctrl+C. The API key remains in the running process and is not saved to disk.

Without credentials, use the [offline preview](../docs/preview/preview.html), which uses fictional sample data.

For HTTP 401 or 403, check your authorization; for HTTP 429, wait before retrying. Do not bypass the provider's rate limits or access controls.

Run the offline bridge unit tests with `python -m unittest test_serve` from this folder. The production build and installation instructions are in the [main README](../README.md).
