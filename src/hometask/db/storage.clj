(ns hometask.db.storage)

(defprotocol IStorage
  "Storage interface"
  (insert! [this doc] "Insert operation")
  (insert-bulk! [this docs] "Bulk insert operation")
  (get-by-id [this id] "Get operation")
  (update! [this doc] "Update operation")
  (delete! [this id] "Delete operation")
  (query [this q] "Query operation")
  (clear! [this] "Clear operation")
  #_(query-indexed [this q index-store] "Optimized query operation"))