(ns hometask.db.index
  (:require
   [hometask.db.storage :refer [IStorage]]))

(defrecord IndexStore [*storage]
  IStorage
  (insert! [{:keys [*storage]} v] (swap! *storage assoc (:_id v) v))
  (insert-bulk! [_ _] (throw (ex-info "Bulk insert is not supported on index store" {})))
  (get-by-id [{:keys [*storage]} id] (get @*storage id))
  (update! [{:keys [*storage]} v] (swap! *storage update (:_id v) merge v))
  (delete! [{:keys [*storage]} id] (swap! *storage dissoc id))
  (query [_ q] (throw (ex-info "Query is not supported on index store" {:query q})))
  (clear! [{:keys [*storage]}] (reset! *storage {}))
  #_(query-indexed [_ q _] (throw (ex-info "Query is not supported on index store" {:query q}))))

(defn make-store []
  (IndexStore. (atom {})))