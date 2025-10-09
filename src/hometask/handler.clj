(ns hometask.handler
  (:require
   [hometask.db.storage :as db]
   [jsonista.core :as json]))

(defn insert! [{store :db doc :body-params}]
  (try
    {:status 201
     :body   (db/insert! store doc)}
    (catch Exception e
      {:status 409
       :body   (merge {:error (ex-message e)}
                      (ex-data e))})))

(defn insert-bulk! [{store :db docs :body-params}]
  (try
    {:status 201
     :body   (db/insert-bulk! store docs)}
    (catch Exception e
      {:status 409
       :body   (merge {:error (ex-message e)}
                      (ex-data e))})))

(defn get-by-id [{store :db params :path-params}]
  (try
    {:status 200
     :body   (db/get-by-id store (parse-long (:id params)))}
    (catch Exception e
      {:status 404
       :body   (merge {:error (ex-message e)}
                      (ex-data e))})))

(defn update! [{store :db doc :body-params}]
  (try
    {:status 200
     :body   (db/update! store doc)}
    (catch Exception e
      {:status 404
       :body   (merge {:error (ex-message e)}
                      (ex-data e))})))

(defn delete! [{store :db params :path-params}]
  (try
    (db/delete! store (parse-long (:id params)))
    {:status 200}
    (catch Exception e
      {:status 404
       :body   (merge {:error (ex-message e)}
                      (ex-data e))})))

(defn query [{store :db body :body-params}]
  (let [q (-> body json/write-value-as-string json/read-value)] ;; that's stupid, should be a better way
    (try
      {:status 200
       :body   (db/query store q)}
      (catch Exception e
        {:status 404
         :body   (merge {:error (ex-message e)}
                        (ex-data e))}))))