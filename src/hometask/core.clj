(ns hometask.core
  (:require
   [hometask.api :as api]
   [hometask.db :as db]
   [integrant.core :as ig]
   [ring.adapter.jetty :refer [run-jetty]]
   [taoensso.timbre :as logging]))

(logging/set-min-level! :info)

(def config
  {:adapter/jetty {:handler (ig/ref :handler/run-app) :port 3000}
   :handler/run-app {:db (ig/ref :database/connection)}
   :database/connection {}})

(defmethod ig/init-key :adapter/jetty [_ {:keys [handler] :as opts}]
  (run-jetty handler (-> opts (dissoc :handler) (assoc :join? false))))

(defmethod ig/init-key :handler/run-app [_ {:keys [db]}]
  (api/router db))

(defmethod ig/init-key :database/connection [_ _]
  (db/make-store))

(defmethod ig/halt-key! :adapter/jetty [_ server]
  (.stop server))

(defmethod ig/halt-key! :database/connection [_ db]
  (db/clear! db))

(defn -main []
  (ig/init config))