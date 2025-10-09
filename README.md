### Start system from REPL (from the hometask.core namespace)
```clj
(def system (-main))
```

### Gracefully shutdown system
```clj
(ig/halt! system)
```

### Run tests from terminal
```bash
clj -A:test
```