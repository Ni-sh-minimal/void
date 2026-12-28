// Void for Windows: serves the app's screens to a window on this computer only, and stores its data.
package main

import (
	"embed"
	"encoding/json"
	"fmt"
	"io"
	"io/fs"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"runtime"
	"strings"
	"sync"
	"time"
)

//go:embed all:ui
var files embed.FS

const addr = "127.0.0.1:43117"

var (
	dir     string
	mu      sync.Mutex
	clients = map[chan string]bool{}
	lastBye = time.Now()
	pending string
	name    = regexp.MustCompile(`^[a-z]{1,20}$`)
)

func open(u string) {
	if runtime.GOOS == "windows" {
		exec.Command("rundll32", "url.dll,FileProtocolHandler", u).Start()
	} else {
		fmt.Println("open", u)
	}
}

// window shows the app in its own window using Edge or Chrome, or falls back to the normal browser.
func window() {
	url := "http://" + addr + "/"
	if os.Getenv("VOID_NOWINDOW") != "" {
		return
	}
	for _, base := range []string{os.Getenv("ProgramFiles(x86)"), os.Getenv("ProgramFiles"), os.Getenv("LocalAppData")} {
		for _, p := range []string{`Microsoft\Edge\Application\msedge.exe`, `Google\Chrome\Application\chrome.exe`} {
			exe := filepath.Join(base, p)
			if base == "" {
				continue
			}
			if _, err := os.Stat(exe); err == nil {
				if exec.Command(exe, "--app="+url, "--user-data-dir="+filepath.Join(dir, "window"), "--window-size=1240,800", "--no-first-run", "--no-default-browser-check").Start() == nil {
					return
				}
			}
		}
	}
	open(url)
}

func send(m string) {
	mu.Lock()
	defer mu.Unlock()
	if len(clients) == 0 {
		pending = m
	}
	for c := range clients {
		select {
		case c <- m:
		default:
		}
	}
}

func write(f string, b []byte) error {
	t := filepath.Join(dir, f+".tmp")
	if err := os.WriteFile(t, b, 0o600); err != nil {
		return err
	}
	return os.Rename(t, filepath.Join(dir, f))
}

func main() {
	base, err := os.UserConfigDir()
	if err != nil {
		base = "."
	}
	dir = filepath.Join(base, "Void")
	os.MkdirAll(dir, 0o700)
	l, err := net.Listen("tcp", addr)
	if err != nil { // already running: ask it for a window
		req, _ := http.NewRequest("POST", "http://"+addr+"/show", nil)
		req.Header.Set("X-Void", "1")
		http.DefaultClient.Do(req)
		return
	}
	ui, _ := fs.Sub(files, "ui")
	static := http.FileServer(http.FS(ui))
	mux := http.NewServeMux()
	mux.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Cache-Control", "no-cache")
		static.ServeHTTP(w, r)
	})
	mux.HandleFunc("/boot.js", func(w http.ResponseWriter, r *http.Request) {
		// Other sites could load a script from here, so refuse any request that did not come from our own page.
		if s := r.Header.Get("Sec-Fetch-Site"); s != "same-origin" {
			http.Error(w, "no", 403)
			return
		}
		store := map[string]string{}
		mu.Lock()
		fsList, _ := filepath.Glob(filepath.Join(dir, "*.json"))
		for _, f := range fsList {
			if b, e := os.ReadFile(f); e == nil {
				store[strings.TrimSuffix(filepath.Base(f), ".json")] = string(b)
			}
		}
		plays, _ := os.ReadFile(filepath.Join(dir, "plays.jsonl"))
		mu.Unlock()
		b, _ := json.Marshal(map[string]any{"store": store, "plays": string(plays)})
		w.Header().Set("Content-Type", "text/javascript")
		w.Header().Set("Cache-Control", "no-store")
		fmt.Fprintf(w, "window.BOOT=%s;", b)
	})
	post := func(p string, f func(path, body string) error) {
		mux.HandleFunc(p, func(w http.ResponseWriter, r *http.Request) {
			if r.Method != "POST" || r.Header.Get("X-Void") == "" {
				http.Error(w, "no", 403)
				return
			}
			b, e := io.ReadAll(http.MaxBytesReader(w, r.Body, 16<<20))
			if e == nil {
				e = f(strings.TrimPrefix(r.URL.Path, p), string(b))
			}
			if e != nil {
				http.Error(w, e.Error(), 400)
			}
		})
	}
	post("/save/", func(k, b string) error {
		if !name.MatchString(k) {
			return fmt.Errorf("bad name")
		}
		mu.Lock()
		defer mu.Unlock()
		return write(k+".json", []byte(b))
	})
	post("/log", func(_, b string) error {
		if !json.Valid([]byte(b)) {
			return fmt.Errorf("bad line")
		}
		mu.Lock()
		defer mu.Unlock()
		f, e := os.OpenFile(filepath.Join(dir, "plays.jsonl"), os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0o600)
		if e != nil {
			return e
		}
		defer f.Close()
		_, e = f.WriteString(strings.ReplaceAll(b, "\n", " ") + "\n")
		return e
	})
	post("/open", func(_, u string) error {
		if u != "spotify:" && !strings.HasPrefix(u, "https://accounts.spotify.com/") && !strings.HasPrefix(u, "https://developer.spotify.com/") {
			return fmt.Errorf("not allowed")
		}
		open(u)
		return nil
	})
	post("/show", func(_, _ string) error { window(); return nil })
	mux.HandleFunc("/callback", func(w http.ResponseWriter, r *http.Request) {
		b, _ := json.Marshal("http://" + addr + r.URL.RequestURI())
		send(string(b))
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		io.WriteString(w, `<!doctype html><title>Void</title><body style="margin:0;height:100vh;display:grid;place-items:center;background:#000;color:#fff;font:24px system-ui">Done. Close this tab and go back to Void.`)
	})
	mux.HandleFunc("/events", func(w http.ResponseWriter, r *http.Request) {
		fl, ok := w.(http.Flusher)
		if !ok {
			return
		}
		w.Header().Set("Content-Type", "text/event-stream")
		c := make(chan string, 4)
		mu.Lock()
		clients[c] = true
		if pending != "" {
			c <- pending
			pending = ""
		}
		mu.Unlock()
		defer func() { mu.Lock(); delete(clients, c); lastBye = time.Now(); mu.Unlock() }()
		io.WriteString(w, ": hi\n\n")
		fl.Flush()
		t := time.NewTicker(20 * time.Second)
		defer t.Stop()
		for {
			select {
			case m := <-c:
				fmt.Fprintf(w, "event: auth\ndata: %s\n\n", m)
			case <-t.C:
				io.WriteString(w, ": still here\n\n")
			case <-r.Context().Done():
				return
			}
			fl.Flush()
		}
	})
	go func() { // leave once the window has been closed for a while
		for range time.Tick(5 * time.Second) {
			mu.Lock()
			quit := len(clients) == 0 && time.Since(lastBye) > 60*time.Second
			mu.Unlock()
			if quit {
				os.Exit(0)
			}
		}
	}()
	go window()
	http.Serve(l, http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Host != addr { // stops other sites from pretending to be this address
			http.Error(w, "no", 403)
			return
		}
		mux.ServeHTTP(w, r)
	}))
}
