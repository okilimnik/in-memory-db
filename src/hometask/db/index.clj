(ns hometask.db.index
  (:require
   [hometask.db.storage :refer [IStorage]]))

(defrecord IndexStore [*storage]
  IStorage
  (insert! [{:keys [*storage]} v] (swap! *storage assoc (:_id v) v))
  (get-by-id [{:keys [*storage]} id] (get @*storage id))
  (update! [{:keys [*storage]} v] (swap! *storage update (:_id v) merge v))
  (delete! [{:keys [*storage]} id] (swap! *storage dissoc id))
  (query [_ q] (throw (ex-info "Operation is not supported on index sore" {:query q}))))

(defn make-store []
  (IndexStore. (atom {})))