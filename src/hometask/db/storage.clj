(ns hometask.db.storage)

(defprotocol IStorage
  "Storage interface"
  (insert! [a b] "bar docs")
  (insert-bulk! [a b] "bar docs")
  (get-by-id [a b] "bar docs")
  (update! [a b] "bar docs")
  (delete! [a b] "bar docs")
  (query [a b] "bar docs"))