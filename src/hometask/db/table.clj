(ns hometask.db.table
  (:require
   [hometask.db.storage :refer [IStorage] :as db]))

(def ^:private docs-comparator #(< (:_id %1) (:_id %2)))

(defn- query-impl [table q])

(defrecord TableStorage [*storage]
  IStorage
  (insert! [{:keys [*storage]} v] (swap! *storage conj v))
  (insert-bulk! [_ _] (throw (ex-info "Bulk insert is not supported on table store" {})))
  (get-by-id [{:keys [*storage]} id] (first (filter #(= (:_id %) id) @*storage)))
  (update! [{:keys [*storage] :as this} v] (let [new-v (merge (db/get-by-id this (:_id v)) v)]
                                             (swap! *storage #(-> % (disj v) (conj new-v)))))
  (delete! [{:keys [*storage]} id] (swap! *storage disj {:_id id}))
  (query [{:keys [*storage]} q] (query-impl @*storage q)))

(defn make-store []
  (TableStorage. (atom (sorted-set-by docs-comparator))))