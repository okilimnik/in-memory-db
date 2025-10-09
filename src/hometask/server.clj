(ns hometask.server
  (:require [integrant.core :as ig]
            [ring.adapter.jetty :as jetty]
            [ring.util.response :as resp]))

(def config
  {:adapter/jetty {:port 3000, :handler (ig/ref :handler/home)}
   :handler/home {:name "Alice"}})

(defmethod ig/init-key :adapter/jetty [_ {:keys [handler] :as opts}]
  (jetty/run-jetty handler (-> opts (dissoc :handler) (assoc :join? false))))

(defmethod ig/init-key :handler/home [_ {:keys [name]}]
  (fn [_] (resp/response (str "Hello " name))))

(defmethod ig/halt-key! :adapter/jetty [_ server]
  (.stop server))

(def system
  (ig/init config))

(defn stop []
  (ig/halt! system))
