(ns hometask.handler
  (:require
   [hometask.db.storage :as db]))

(defn insert! [store doc]
  (db/insert! store doc))

(defn insert-bulk! [store docs]
  (db/insert-bulk! store docs))

(defn get-by-id [store id]
  (db/get-by-id store id))

(defn update! [store doc]
  (db/update! store doc))

(defn delete! [store id]
  (db/delete! store id))

(defn query [store q]
  (db/query store q))