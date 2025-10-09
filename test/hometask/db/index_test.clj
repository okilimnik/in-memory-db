(ns hometask.db.index-test
  (:require [clojure.test :refer [is deftest]]
            [hometask.db.index :as sut]
            [hometask.db.storage :as db]))

(deftest insert-test
  (let [store (sut/make-store)
        doc1 {:_id 0 :price 4}
        doc2 {:_id 5 :price 3}
        doc3 {:_id 4 :price 8}]
    (is (= {0 {:_id 0 :price 4}} (db/insert! store doc1)))
    (is (= {0 {:_id 0 :price 4}
            5 {:_id 5 :price 3}} (db/insert! store doc2)))
    (is (= {0 {:_id 0 :price 4}
            5 {:_id 5 :price 3}
            4 {:_id 4 :price 8}} (db/insert! store doc3)))))

(deftest get-by-id-test
  (let [store (sut/make-store)
        docs [{:_id 0 :price 4} {:_id 5 :price 3} {:_id 4 :price 8}]]
    (doseq [doc docs]
      (db/insert! store doc))
    (is (= (first docs) (db/get-by-id store 0)))))

(deftest update-test
  (let [store (sut/make-store)
        docs [{:_id 0 :price 4} {:_id 5 :price 3}]]
    (doseq [doc docs]
      (db/insert! store doc))
    (is (= {0 {:_id 0 :price 4}
            5 {:_id 5 :price 2}} (db/update! store {:_id 5 :price 2})))))

(deftest delete-test
  (let [store (sut/make-store)
        docs [{:_id 0 :price 4} {:_id 5 :price 3} {:_id 4 :price 8}]]
    (doseq [doc docs]
      (db/insert! store doc))
    (is (= {0 {:_id 0 :price 4}
            4 {:_id 4 :price 8}} (db/delete! store 5)))))
