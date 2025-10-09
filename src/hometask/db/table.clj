(ns hometask.db.table
  (:require
   [clojure.string :as str]
   [hometask.db.storage :refer [IStorage] :as db]
   [hometask.utils :refer [deep-merge]]))

(def ^:private docs-comparator #(< (:_id %1) (:_id %2)))

(defn- apply-limit [docs limit]
  (if limit
    (take limit docs)
    docs))

(defn- projection->path [projection]
  (->> (str/split projection #"\.")
       (mapv keyword)))

(def ^:private sort-mapping {1 #(compare %1 %2) -1 #(compare %2 %1)})

(defn- apply-sort [docs sorting]
  (if sorting
    (let [[projection direction] (apply vec sorting)]
      (sort-by #(get-in % (projection->path projection)) (get sort-mapping direction) docs))
    docs))

(defn- apply-projections [docs projections]
  (let [paths (map projection->path projections)]
    (for [doc docs]
      (reduce #(deep-merge %1 (assoc-in {} %2 (get-in doc %2))) {:_id (:_id doc)} paths))))

(def filter-ops-mapping
  {"$or" 'or "$and" 'and "$not" 'not "$gte" <= "$gt" < "$lte" >= "$lt" > "$eq" = "$ne" not=})

(defn- clause->fn [clause]
  (let [[k v] (first clause)
        projection (projection->path k)
        items (into [] v)]
    (fn [doc]
      (cons 'and (map (fn [[op op-val]] (seq (conj [(get filter-ops-mapping op) op-val] (get-in doc projection)))) items)))))

(defn create-filter [filter-clause]
  (let [[outer inner] (apply vec filter-clause)
        outer-logical-clause (get filter-ops-mapping outer)
        pred-form (fn [doc]
                    (cond
                      (= outer "$not") (list outer-logical-clause ((clause->fn inner) doc))
                      outer-logical-clause (cons outer-logical-clause (map #((clause->fn %) doc) inner))
                      :else
                      ((clause->fn filter-clause) doc)))]
    (fn [doc]
      (eval (pred-form doc)))))

(defn- apply-filters [docs filter-clause]
  (if filter-clause
    (filter (create-filter filter-clause) docs)
    docs))

(defn- query-impl
  "Query supports filtering, projection, sorting and limiting:
   Filtering:
      $or: [ <expr>, ... ]  - Logical OR of multiple exprs
      $and: [ <expr>, ... ] - Logical AND of multiple exprs
      $not: <expr>          - Logical NOT of a single expr
  
      Example filter:
      {\"$and\" [{\"price\" {\"$gte\" 10 \"$lte\" 20}} {\"stock\" {\"$gt\" 0}}]}
      {\"supplier.country\" {\"$eq\" \"US\"}}}
      {\"$or\" [{\"discontinued\" {\"$eq\" false}} {\"stock\" {\"$gte\" 10}}]}
   
   Projection:
      {\"project\" [\"name\", \"price\", \"supplier.country\"]}
   
   Sorting. Use 1 for ascending and -1 for descending. Only single-field sorting will be supported.
      {\"sort\" { \"price\" 1 }}
   
   Limit:
      {\"limit\": 1}
   
   Example query: 
      {\"filter\" {\"$and\" [{\"price\" {\"$gte\" 10 \"$lte\" 20}} {\"stock\" {\"$gt\" 0}}]}
       \"project\" [\"name\", \"price\"],
       \"sort\" { \"price\" 1 }
       \"limit\": 1}
   "
  [table q]
  (-> table
      (apply-filters (get q "filter"))
      (apply-projections (get q "project"))
      (apply-sort (get q "sort"))
      (apply-limit (get q "limit"))))

;; TODO: what does this requirement even mean???
(defn- query-indexed-impl [table q index-store]
  #_(let [[outer inner] (apply vec (get q "filter"))]
      (if (= outer "_id")
        (let [[op op-val] (apply vec inner)]
          (if (= op "$eq")
            (let [rows (select-keys)]))))))

(defrecord TableStorage [*storage]
  IStorage
  (insert! [{:keys [*storage]} v] (swap! *storage conj v))
  (insert-bulk! [_ _] (throw (ex-info "Bulk insert is not supported on table store" {})))
  (get-by-id [{:keys [*storage]} id] (first (filter #(= (:_id %) id) @*storage)))
  (update! [{:keys [*storage] :as this} v] (let [new-v (merge (db/get-by-id this (:_id v)) v)]
                                             (swap! *storage #(-> % (disj v) (conj new-v)))))
  (delete! [{:keys [*storage]} id] (swap! *storage disj {:_id id}))
  (query [{:keys [*storage]} q] (query-impl @*storage q))
  (clear! [{:keys [*storage]}] (reset! *storage (sorted-set-by docs-comparator)))
  #_(query-indexed [{:keys [*storage]} q index-store] (query-indexed-impl @*storage q index-store)))

(defn make-store []
  (TableStorage. (atom (sorted-set-by docs-comparator))))