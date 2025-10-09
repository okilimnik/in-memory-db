(ns hometask.db.table 
  (:require
   [hometask.db.storage :refer [IStorage]]))

(def store (ref (sorted-set-by :_id)))

(defrecord IndexStorage [*storage]
  IStorage
  (insert! [this a b] "bar docs")
  (insert-bulk! [this a b] "bar docs")
  (get-by-id [this a b] "bar docs")
  (update! [this a b] "bar docs")
  (delete! [this a b] "bar docs")
  (query [this a b] "bar docs"))

(defn make-store []
  (IndexStorage. store))