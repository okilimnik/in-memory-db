(ns hometask.db.btree-test
  (:require [clojure.test :refer [is are deftest testing]]
            [hometask.db.btree :as sut]))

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

(deftest insert-deletion-test
  (testing "same order test"
    (let [samples (map hash-map (repeat :_id) (range 100))
          tree (reduce sut/insert nil samples)]
      (is (valid-tree? tree))
      (is (nil? (reduce sut/delete tree samples)))))
  (testing "reverse order test"
    (let [samples (map hash-map (repeat :_id) (range 100))
          tree (reduce sut/insert nil samples)]
      (is (valid-tree? tree))
      (is (nil? (reduce sut/delete tree (reverse samples))))))
  (testing "random order test"
    (let [samples (map hash-map (repeat :_id) (range 100))
          tree (reduce sut/insert nil (shuffle samples))]
      (is (valid-tree? tree))
      (is (nil? (reduce sut/delete tree (shuffle samples)))))))