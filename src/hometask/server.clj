(ns hometask.server
  (:require
   [ring.adapter.jetty :refer [run-jetty]]))

(def socket (atom nil))

(defn handler [on-message request]
  {:status 200
   :headers {"Content-Type" "text/html"}
   :body "Hello World"})

(defn start! [handler]
  (run-jetty handler {:port 3000
                      :join? false}))