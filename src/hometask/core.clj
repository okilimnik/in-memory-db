(ns hometask.core
  (:require
   [clojure.zip :as z]))

(def LEAF-MAX-LENGTH 12)

(def db
  {:autoincrement (atom 0)
   :items {:_id (atom (z/seq-zip '()))}})

(defn lookup [index id]
  (loop [location (-> index z/down z/rightmost)
         leaf? false]
    (let [[{:keys [_id]}] (z/node location)]
      (cond
        (> id _id) (if-let [next-location (-> location z/down)]
                     (recur next-location true)
                     location)
        (< id _id) (if-let [next-location (-> location z/left)]
                     (recur next-location true)
                     location)
        :else (if leaf?
                location
                ;; the root node doesn't contain values, only IDs
                (recur (-> location z/down) true))))))

(defn balanced-insert [location item]
  (let [items (first location)
        split-index (/ LEAF-MAX-LENGTH 2)
        [lefts parent rights] [(take (dec split-index) items) (nth items split-index) (drop split-index)]]))

(defn create! [coll item]
  (dosync
   (let [id (or (:_id item) (commute (:autoincrement db) inc))]
     (alter (-> db coll :_id) (fn [index]
                                (let [location (lookup index id)
                                      value (z/node location)]
                                  (if (= (:_id value) id)
                                    (throw (ex-info "Value with such ID already exists!" {:_id id}))
                                    (if (< (count (first location)) LEAF-MAX-LENGTH)
                                      (if (> id (:_id value))
                                        (z/insert-right location item)
                                        (z/insert-left location item))
                                      (balanced-insert location item)))))))))

(defn update! [coll item]
  (dosync
   (alter (-> db coll :_id) (fn [index]
                              (when-let [location (lookup index (:_id item))])))))

(defn get!
  [coll id]
  (let [index (-> db coll :_id)
        location (lookup @index id)
        value (z/node location)]
    (when (= (:_id value) id)
      value)))

(defn delete! [coll id]
  (dosync
   (alter (-> db coll :_id) (fn [index]
                              (let [location (lookup index id)]
                                (z/remove location))))))

#_(defn query [{:keys [filter project sort limit]}])

(def my-tree (atom (z/seq-zip '())))
(swap! my-tree z/insert-child 10)
(swap! my-tree (fn [tree]
                 (-> tree z/next (z/insert-left 5) z/root)))

(defn root? [node]
  (-> node z/prev nil?))

#_(root? (z/seq-zip '()))

(defn root-insert [node k]
  (loop [loc (z/rightmost node)]
    (if (> k (z/node loc))
      (z/root (z/insert-right loc k))
      (if (z/end? ))
      (recur (z/left loc)))))

(defn insert [n]
  (let [root (z/next @my-tree)]
    (if-let [node (z/node root)]
      (if (> n node)
        (swap! my-tree (fn [_]
                         (-> root (z/insert-right n) z/root)))
        (swap! my-tree (fn [_]
                         (-> root (z/insert-left n) z/root))))
      (swap! my-tree z/insert-child n))))

