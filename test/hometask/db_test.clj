(ns hometask.db-test
  (:require [clojure.test :refer [is deftest]]
            [hometask.db :as sut]
            [hometask.db.storage :as db]))

(deftest insert-test
  (let [store (sut/make-store)
        doc1 {:_id 0 :price 4}
        doc2 {:price 5}]
    (is (= {:_id 0, :price 4} (db/insert! store doc1)))
    (is (= {:_id 1, :price 5} (db/insert! store doc2)))))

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
    (db/update! store {:_id 5 :price 2})
    (is (= {:_id 5 :price 2} (db/get-by-id store 5)))))

(deftest delete-test
  (let [store (sut/make-store)
        docs [{:_id 0 :price 4} {:_id 5 :price 3} {:_id 4 :price 8}]]
    (doseq [doc docs]
      (db/insert! store doc))
    (db/delete! store 5)
    (is (= nil (db/get-by-id store 5)))))
