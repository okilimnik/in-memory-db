(ns hometask.db
  (:require [hometask.db.btree :as index]))

(def supported-collections #{:items})

(def store {:items (ref [])})

;; TODO: id autogeneration

(defn docs-comparator [a b] (and (:_id a) (:_id b) (= (:_id a) (:_id b))))

(defn collection-check [coll]
  (when-not (supported-collections coll)
    (throw (ex-info "No such collection." {:collection (name coll)}))))

(defn insert-sync [coll doc]
  (if-let [_new? (not (index/search @(coll index/store) (:_id doc)))]
    (do (alter (coll index/store) index/insert doc)
        (alter (coll store) conj doc))
    (throw (ex-info "Document with such ID already exists." {:_id (:_id doc)}))))

(defn insert [coll doc]
  (collection-check coll)
  (dosync
   (insert-sync coll doc)))

(defn bulk-insert [coll & docs]
  (collection-check coll)
  (dosync
   (reduce (partial insert-sync coll) (sort-by :_id docs))))

(defn get-by-id [coll id]
  (collection-check coll)
  (index/search @(coll index/store) id))

(defn update! [coll doc]
  (collection-check coll)
  (if (:_id doc)
    ;; we need position anyway, so we use binary search instead of b-tree lookup
    (let [position (java.util.Collections/binarySearch @(coll store) doc docs-comparator)]
      (if (>= position 0)
        (dosync
         (alter (coll index/store) index/update! doc)
         (alter (coll store) #(assoc % position doc)))
        (throw (ex-info "No such document." {:_id (:_id doc)}))))
    (throw (ex-info "Update operation requires document ID." {}))))

(defn delete [coll id]
  (collection-check coll)
  (dosync
   (alter (coll index/store) index/delete id)
   (alter (coll store) #(filterv (fn [{:keys [_id]}] (not= id _id)) %))))

(defn query [coll q]
  (collection-check coll))