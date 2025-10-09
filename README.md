## In-memory database implementation
It uses sorted-set as a records table and hash-map as an index store.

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

### API tests
Use Bruno requests collection from the bruno-test-suit folder.
The insert bulk request adds a bunch of data, which the projection and filtering can be tested on.