(ns hometask.db.btree-test
  (:require [clojure.test :refer [is are deftest testing]]
            [hometask.db.btree :as sut]))

(defn btree? [tree]
  (clojure.walk/postwalk identity tree))

(def tree (atom '(0 ()) :validator btree?))

(deftest my-test
  (swap! tree #(reduce insert % (range 100)))

  (swap! tree #(reduce (fn [acc itm]
                         (if (search acc itm)
                           (delete acc itm)
                           acc)) % (range 100)))

  #_(search @tree 0)


  (delete @tree 56))