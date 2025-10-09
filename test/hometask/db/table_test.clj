(ns hometask.db.table-test
  (:require [clojure.test :refer [is deftest testing]]
            [hometask.db.table :as sut]
            [hometask.db.storage :as db]))

(deftest insert-test
  (let [store (sut/make-store)
        doc1 {:_id 0 :price 4}
        doc2 {:_id 5 :price 3}
        doc3 {:_id 4 :price 8}]
    (is (= #{doc1} (db/insert! store doc1)))
    (is (= #{doc1 doc2} (db/insert! store doc2)))
    (is (= #{doc1 doc3 doc2} (db/insert! store doc3)))))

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
    (is (= #{{:_id 0 :price 4} {:_id 5 :price 2}} (db/update! store {:_id 5 :price 2})))))

(deftest delete-test
  (let [store (sut/make-store)
        docs [{:_id 0 :price 4} {:_id 5 :price 3} {:_id 4 :price 8}]]
    (doseq [doc docs]
      (db/insert! store doc))
    (is (= #{{:_id 0 :price 4} {:_id 4 :price 8}} (db/delete! store 5)))))

(deftest projection->path-test
  (is (= [:supplier :country] (#'sut/projection->path "supplier.country"))))

(deftest apply-sort-test
  (testing "sorts strings"
    (let [docs [{:id 1 :supplier {:country "USA"}}
                {:id 2 :supplier {:country "Canada"}}]]
      (is (= [{:id 1 :supplier {:country "USA"}}
              {:id 2 :supplier {:country "Canada"}}] (#'sut/apply-sort docs {"supplier.country" -1})))
      (is (= [{:id 2 :supplier {:country "Canada"}}
              {:id 1 :supplier {:country "USA"}}] (#'sut/apply-sort docs {"supplier.country" 1})))))
  (testing "sorts numbers"
    (let [docs [{:id 1 :supplier {:country-code 1}}
                {:id 2 :supplier {:country-code 2}}]]
      (is (= [{:id 2 :supplier {:country-code 2}}
              {:id 1 :supplier {:country-code 1}}] (#'sut/apply-sort docs {"supplier.country-code" -1})))
      (is (= [{:id 1 :supplier {:country-code 1}}
              {:id 2 :supplier {:country-code 2}}] (#'sut/apply-sort docs {"supplier.country-code" 1}))))))

(deftest apply-projections-test
  (let [docs [{:_id 1
               :name "Alan"
               :surname "Jabb"
               :supplier {:country "USA"
                          :country-code 1
                          :tel-code "+1"}}
              {:_id 2
               :name "Burk"
               :surname "Wirk"
               :supplier {:country "Canada"
                          :country-code 2
                          :tel-code "+2"}}]]
    (is (= [{:_id 1
             :name "Alan"
             :supplier {:country "USA"
                        :country-code 1}}
            {:_id 2
             :name "Burk"
             :supplier {:country "Canada"
                        :country-code 2}}] (#'sut/apply-projections docs ["name" "supplier.country" "supplier.country-code"])))))

(deftest apply-filters-test
  (let [docs [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}
              {:_id 2
               :name "Burk"
               :price 40
               :supplier {:country "Canada"
                          :country-code 2}}
              {:_id 3
               :name "Birk"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}
              {:_id 4
               :name "Stefan"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}]]
    (testing "$or"
      (is (= docs (#'sut/apply-filters docs {"$or" [{"price" {"$gte" 10 "$lte" 20}}
                                                    {"supplier.country" {"$eq" "Canada"}}]})))
      (is (= [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}
              {:_id 2
               :name "Burk"
               :price 40
               :supplier {:country "Canada"
                          :country-code 2}}] (#'sut/apply-filters docs {"$or" [{"price" {"$lt" 20}}
                                                                               {"name" {"$eq" "Burk"}}]}))))

    (testing "$and"
      (is (= [{:_id 3
               :name "Birk"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}
              {:_id 4
               :name "Stefan"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}] (#'sut/apply-filters docs {"$and" [{"price" {"$gte" 10}}
                                                                                {"supplier.country" {"$eq" "France"}}]}))))

    (testing "$not"
      (is (= [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}] (#'sut/apply-filters docs {"$not" {"price" {"$gte" 20}}}))))

    (testing "$eq"
      (is (= [{:_id 3
               :name "Birk"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}
              {:_id 4
               :name "Stefan"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}] (#'sut/apply-filters docs {"price" {"$eq" 20}}))))

    (testing "$ne"
      (is (= [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}
              {:_id 2
               :name "Burk"
               :price 40
               :supplier {:country "Canada"
                          :country-code 2}}] (#'sut/apply-filters docs {"price" {"$ne" 20}}))))

    (testing "$gt"
      (is (= [{:_id 2
               :name "Burk"
               :price 40
               :supplier {:country "Canada"
                          :country-code 2}}] (#'sut/apply-filters docs {"price" {"$gt" 20}}))))

    (testing "$gte"
      (is (= [{:_id 2
               :name "Burk"
               :price 40
               :supplier {:country "Canada"
                          :country-code 2}}
              {:_id 3
               :name "Birk"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}
              {:_id 4
               :name "Stefan"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}] (#'sut/apply-filters docs {"price" {"$gte" 20}}))))

    (testing "$lt"
      (is (= [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}] (#'sut/apply-filters docs {"price" {"$lt" 20}}))))

    (testing "$lte"
      (is (= [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}
              {:_id 3
               :name "Birk"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}
              {:_id 4
               :name "Stefan"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}] (#'sut/apply-filters docs {"price" {"$lte" 20}}))))

    (testing "dotted path"
      (is (= [{:_id 1
               :name "Alan"
               :price 15
               :supplier {:country "USA"
                          :country-code 1}}] (#'sut/apply-filters docs {"supplier.country" {"$eq" "USA"}})))
      (is (= [{:_id 3
               :name "Birk"
               :price 20
               :supplier {:country "France"
                          :country-code 3}}] (#'sut/apply-filters docs {"$and" [{"name" {"$eq" "Birk"}}
                                                                                {"supplier.country-code" {"$gt" 2}}]}))))))
