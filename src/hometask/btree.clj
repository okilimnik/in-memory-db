(ns hometask.btree)

;; node examples
;; '(0 ()) - empty root node
;; '(3 (1 14 45)) - leaf node
;; '(3 (k1 k2 k3) (child1 child2 child3 child4)) - internal node

;; minimim degree, must be >= 2
(def t 3)

(def tree (atom '(0 ())))

(defn search [x k]
  (let [[n keys & [children]] x]
    (loop [i 0]
      (if (and (< i n) (> k (nth keys i)))
        (recur (inc i))
        (if (and (< i n) (= k (nth keys i)))
          (list x i)
          (when (first children) ;; internal node? TODO: better check?
            (search (nth children i) k)))))))

(comment
  (def tree1 '(3 (1 14 45)))

  (def tree2 '(3 (1 14 45) ((1 (0)) (2 (3 4)) (2 (16 18)) (2 (47 52)))))

  (search tree1 14)

  (search tree2 52)
  )

(defn split-child [x i]
  (let [[x-n x-keys & [x-children]] x
        [_ y-keys & [y-children]] (nth x-children i)
        a (list (dec t) (take (dec t) y-keys) (take t y-children))
        b (list (dec t) (drop t y-keys) (drop t y-children))]
    ;; TODO: optimize with rrb vectors?
    (list (inc x-n)
          (concat (take i x-keys)
                  (cons (nth y-keys (dec t)) (drop i x-keys)))
          (concat (take i x-children)
                  (list a b)
                  (drop (inc i) x-children)))))

(defn split-root [x]
  (split-child (list 0 '() (list x)) 0))

(comment
  (split-root @tree)
  )

(defn full? [n]
  (= n (dec (* 2 t))))

(defn insert-non-full [x k]
  (let [[n keys & [children]] x]
    (if (first children) ;; internal node?
      (let [i (loop [i (dec n)]
                (if (and (>= i 1) (< k (nth keys i)))
                  (recur (dec i))
                  i))
            new-x (if (full? (first (nth children i)))
                    (split-child x i)
                    x)
            [new-x-n new-x-keys & [new-x-children]] new-x
            new-i (if (> k (nth new-x-keys i))
                    (inc i)
                    i)
            z (insert-non-full (nth new-x-children new-i) k)]
        (list new-x-n new-x-keys
              (concat (take new-i new-x-children)
                      (cons z (drop (inc new-i) new-x-children)))))
      (list (inc n)
            (concat (take-while #(< % k) keys)
                    (cons k (drop-while #(< % k) keys)))))))

(defn insert [x k]
  (let [[n] x]
    (if (full? n)
      (insert-non-full (split-root x) k)
      (insert-non-full x k))))

(defn delete [x k]
  (let [[n keys & [children]] x]
    (loop [i 0]
      (if (and (< i n) (> k (nth keys i)))
        (recur (inc i))
        (if (and (< i n) (= k (nth keys i)))
          (if (first children) ;; internal node?
            (let [a (nth children i)
                  b (nth children (inc i))
                  [a-n a-keys & [a-children]] a
                  [b-n b-keys & [b-children]] b]
              (cond
                (>= a-n t) (let [k' (last a-keys)
                                 new-a (delete a k')]
                             (list n (concat (take i keys)
                                             (cons k' (drop (inc i) keys)))
                                   (concat (take i children)
                                           (cons new-a (drop (inc i) children)))))
                (and (= a-n (dec t))
                     (>= b-n t)) (let [k' (first b-keys)
                                       new-b (delete b k')]
                                   (list n (concat (take i keys)
                                                   (cons k' (drop (inc i) keys)))
                                         (concat (take (inc i) children)
                                                 (cons new-b (drop (+ i 2) children)))))
                (and (= a-n (dec t))
                     (= b-n (dec t))) (let [new-a (list (+ a-n b-n) (concat a-keys b-keys) (concat a-children b-children))
                                            new-n (dec n)]
                                        (if (zero? new-n)
                                          new-a
                                          (list new-n (concat (take i keys)
                                                              (drop (inc i) keys))
                                                (concat (take i children)
                                                        (cons new-a (drop (+ i 2) children))))))))

            (list (dec n) (remove #(= % k) keys) children))
          (if (first children) ;; internal node? TODO: better check?
            (let [z (delete (nth children i) k)]
              (list n keys
                    (concat (take i children)
                            (cons z (drop (inc i) children)))))
            x))))))

(swap! tree insert 22)
(search @tree 90)

(swap! tree delete 322)
(delete @tree 56)