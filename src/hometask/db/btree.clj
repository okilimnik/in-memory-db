(ns hometask.db.btree)

;; node type examples
;; '(0 ()) - empty root node
;; '(3 (1 14 45) ()) - leaf node
;; '(3 (k1 k2 k3) (child1 child2 child3 child4)) - internal node

;; minimum degree, must be >= 2
(def t 3)

(def store {:items (ref nil)})

(declare update!)
(declare delete)
(declare insert)

(defn- update-at [s i v]
  (concat (take i s)
          (cons v (drop (inc i) s))))

(defn- insert-at [s i v]
  (concat (take i s)
          (cons v (drop i s))))

(defn- drop-at [s i]
  (concat (take i s) (drop (inc i) s)))

(defn- find-i [n keys k]
  (loop [i (dec n)]
    (if (and (>= i 1) (< (:_id k) (:_id (nth keys i))))
      (recur (dec i))
      i)))

(defn search [x k]
  (let [[n keys & [children]] x]
    (loop [i 0]
      (if (and (< i n) (> (:_id k) (:_id (nth keys i))))
        (recur (inc i))
        (if (and (< i n) (= (:_id k) (:_id (nth keys i))))
          (nth keys i)
          (when (first children) ;; internal node? TODO: better check?
            (search (nth children i) k)))))))

(defn- split-child [x i]
  (let [[x-n x-keys & [x-children]] x
        [_ y-keys & [y-children]] (nth x-children i)
        a (list (dec t) (take (dec t) y-keys) (take t y-children))
        b (list (dec t) (drop t y-keys) (drop t y-children))]
    ;; TODO: optimize with rrb vectors?
    (list (inc x-n) (insert-at x-keys i (nth y-keys (dec t)))
          (concat (take i x-children)
                  (list a b)
                  (drop (inc i) x-children)))))

(defn- split-root [x]
  (split-child (list 0 '() (list x)) 0))

(defn- full? [n]
  (= n (dec (* 2 t))))

(defn- insert-non-full [x k]
  (let [[n keys & [children]] x]
    (if (first children) ;; internal node?
      (let [i (find-i n keys k)
            [new-x splitted?] (if (full? (first (nth children (inc i))))
                                (list (split-child x (inc i)) true)
                                (list x false))
            [new-x-n new-x-keys & [new-x-children]] new-x
            new-i (cond-> i
                    (> (:_id k) (:_id (nth new-x-keys i))) inc
                    splitted? inc)
            z (insert (nth new-x-children new-i) k)
            new-x (list new-x-n new-x-keys
                        (concat (take new-i new-x-children)
                                (cons z (drop (inc new-i) new-x-children))))]
        (prn "new-x: " new-x)
        new-x)
      (let [new-x (list (inc n)
                        (concat (take-while #(< (:_id %) (:_id k)) keys)
                                (cons k (drop-while #(< (:_id %) (:_id k)) keys)))
                        '())]
        (prn "new-x leaf: " new-x)
        new-x))))

(defn insert [x k]
  (if x
    (let [[n] x]
      (if (full? n)
        (insert-non-full (split-root x) k)
        (insert-non-full x k)))
    (list 1 (list k) '())))

(defn- flatten-check [x]
  (let [[n _ & [children]] x]
    (if (= n 0)
      (first children)
      x)))

(defn- delete-in-node [[n keys & [children]] k i]
  (prn "delete-in-node")
  (prn "x: " [n keys children])
  (prn "k: " k)
  (prn "i: " i)
  (if (first children) ;; internal node?
    (let [a (nth children i)
          b (nth children (inc i))
          [a-n a-keys & [a-children]] a
          [b-n b-keys & [b-children]] b]
      (cond
        (>= a-n t)
        (do
          (prn "(>= a-n t)")
          (let [k' (last a-keys)
                new-a (delete-in-node a k' (dec a-n))]
            (list n (update-at keys i k')
                  (concat (take i children)
                          (cons new-a (drop (inc i) children))))))
        (and (= a-n (dec t))
             (>= b-n t))
        (do
          (prn "(and (= a-n (dec t)) (>= b-n t))")
          (let [k' (first b-keys)
                new-b (delete-in-node b k' 0)]
            (list n (update-at keys i k')
                  (concat (take (inc i) children)
                          (cons new-b (drop (+ i 2) children))))))
        (and (= a-n (dec t))
             (= b-n (dec t)))
        (do (prn "(and (= a-n (dec t)) (= b-n (dec t)))")
            (let [new-a (list (+ a-n b-n) (concat a-keys b-keys) (concat a-children b-children))]
              (flatten-check
               (list (dec n) (concat (take i keys)
                                     (drop (inc i) keys))
                     (concat (take i children)
                             (cons new-a (drop (+ i 2) children)))))))))
    (do
      (prn "res: " (flatten-check
                    (list (dec n) (drop-at keys i) children)))
      (flatten-check
       (list (dec n) (drop-at keys i) children)))))

(defn- delete-in-child [x k i]
  (prn "delete-in-child")
  (prn "x: " x)
  (prn "k: " k)
  (let [[n keys & [children]] x
        z (nth children i)
        a (when (> i 0) (nth children (dec i)))
        b (when (< i n) (nth children (inc i)))
        [z-n z-keys & [z-children]] z
        [a-n a-keys & [a-children]] a
        [b-n b-keys & [b-children]] b]
    (prn "z: " z)
    ;(prn "a: " a)
   ; (prn "b: " b)
    (if (= z-n (dec t))
      (cond
        (and a (>= a-n t))
        (do
          (prn "(and a (>= a-n t))")
          (let [new-z (list (inc z-n) (cons (nth keys i) z-keys)
                            (cons (last a-children) z-children))
                new-a (list (dec a-n) (drop-last a-keys) (drop-last a-children))
                new-x (list n (cons (last a-keys) (drop-at keys i))
                            (concat (take (dec i) children)
                                    (concat [new-a new-z] (drop (inc i) children))))]
            (recur new-x k i)))
        (and b (>= b-n t))
        (do
          (prn "(and b (>= b-n t))")
          (let [new-z (list (inc z-n) (concat z-keys [(nth keys i)])
                            (concat z-children (when-let [b-child (first b-children)]
                                                 [b-child])))
                new-b (list (dec b-n) (drop 1 b-keys) (drop 1 b-children))
                new-x (list n (concat (drop-at keys i) [(first b-keys)])
                            (concat (take i children)
                                    (concat [new-z new-b] (drop (+ i 2) children))))]
            ;(prn "new-z: " new-z)
            ;(prn "new-b: " new-b)
            ;(prn "new-x: " new-x)
            (recur new-x k i)))
        a
        (do
          (prn "a")
          (let [x-key-pos (ffirst (filter (fn [[_ itm]] (> (:_id (first z-keys)) (:_id itm) (:_id (last a-keys)))) (map-indexed vector keys)))
                _ (prn "x-key-pos: " x-key-pos)
                _ (prn "i: " i)
                _ (prn "x: " x)
                new-z (list (inc (+ z-n a-n)) (concat a-keys [(nth keys i)] z-keys)
                            (concat a-children z-children))
                new-x (list (dec n) (drop-at keys i)
                            (concat (take i children)
                                    (cons new-z (drop (+ i 2) children))))]
            (prn "new-z: " new-z)
            (prn "new-x: " new-x)
            (delete (flatten-check new-x) k)))
        b
        (do
          (prn "b")
          (let [x-key-pos (ffirst (filter (fn [[_ itm]] (> (:_id (first z-keys)) (:_id itm) (:_id (last a-keys)))) (map-indexed vector keys)))
                _ (prn "x-key-pos: " x-key-pos)
                _ (prn "i: " i)
                _ (prn "x: " x)
                new-z (list (inc (+ z-n b-n)) (concat z-keys (cons (nth keys i) b-keys))
                            (concat z-children b-children))
                new-x (list (dec n) (drop-at keys i)
                            (concat (take i children)
                                    (cons new-z (drop (+ i 2) children))))]
            (prn "new-z: " new-z)
            (prn "new-x: " new-x)
            (delete (flatten-check new-x) k))))
      (do
        (prn "not (= z-n (dec t))")
        (let [new-z (delete z k)
              new-x (list n keys (update-at children i new-z))]
          (prn "new-z: " new-z)
          (prn "new-x: " new-x)
          new-x)))))

(defn delete [x k]
  (prn "deleting " k)
  (when x
    (let [[n keys] x]
      (loop [i 0]
        (if (and (< i n) (> (:_id k) (:_id (nth keys i))))
          (recur (inc i))
          (if (= (:_id k) (:_id (nth keys i)))
            (delete-in-node x k i)
            (delete-in-child x k i)))))))

(defn- update-in-node [[n keys & [children]] k i]
  (list (dec n) (update-at keys i k) children))

(defn- update-in-child [[n keys & [children]] k i]
  (let [z (nth children i)
        new-z (update! z k)
        new-x (list n keys (update-at children i new-z))]
    new-x))

(defn update! [x k]
  (prn "updating " k)
  (when x
    (let [[n keys] x]
      (loop [i 0]
        (if (and (< i n) (> (:_id k) (:_id (nth keys i))))
          (recur (inc i))
          (if (= (:_id k) (:_id (nth keys i)))
            (update-in-node x k i)
            (update-in-child x k i)))))))

(defn- valid-tree? [tree]
  (try
    (boolean
     (tree-seq (fn [[n keys & [children]]]
                 (and
                  (or (pos? n) (throw (ex-info "Invalid tree" {})))
                  (or (= n (count keys)) (throw (ex-info "Invalid tree" {})))
                  (if (seq children)
                    (or (= (count children) (inc n)) (throw (ex-info "Invalid tree" {})))
                    true))) #(nth % 2) tree))
    (catch Exception _ false)))

(defn insert-deletion-test []
  #_(prn "same order test")
  #_(let [samples (map hash-map (repeat :_id) (range 100))
          tree (reduce insert nil samples)]
      (prn (valid-tree? tree))
      (prn (nil? (reduce delete tree samples))))
  (prn "reverse order test")
  (let [samples (map hash-map (repeat :_id) (range 100))
        tree (reduce insert nil samples)]
    (prn (valid-tree? tree))
    (prn (nil? (reduce delete tree (reverse samples)))))
  #_(prn "random order test")
  #_(let [samples (map hash-map (repeat :_id) (range 100))
          tree (reduce insert nil (shuffle samples))]
    ;tree
      (prn (nil? (reduce delete tree (shuffle samples))))))