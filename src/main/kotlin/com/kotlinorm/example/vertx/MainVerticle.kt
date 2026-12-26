package com.kotlinorm.example.vertx

import com.kotlinorm.Kronos
import com.kotlinorm.beans.config.Naming
import com.kotlinorm.example.vertx.pojos.User
import com.kotlinorm.wrappers.KronosJdbcWrapper
import com.squareup.moshi.Moshi
import com.squareup.moshi.adapter
import io.vertx.core.AbstractVerticle
import io.vertx.core.Promise
import org.apache.commons.dbcp2.BasicDataSource

class MainVerticle : AbstractVerticle() {
  private val ds = BasicDataSource().apply {
    url = System.getenv("MYSQL_JDBC_URL") ?: "jdbc:mysql://localhost:3306/kotlinorm"
    username = System.getenv("MYSQL_USERNAME") ?: "root"
    password = System.getenv("MYSQL_PASSWORD").orEmpty()
  }
  private val wrapper by lazy { KronosJdbcWrapper(ds) }

  @OptIn(ExperimentalStdlibApi::class)
  override fun start(startPromise: Promise<Void>) {
    Kronos.apply {
      dataSource = { wrapper }
      naming.column = Naming.LINE_HUMP
      naming.table = Naming.LINE_HUMP
    }
    vertx
      .createHttpServer()
      .requestHandler { req ->
        val user = User()
        req.response()
          .putHeader("content-type", "application/json")
          .end(
              Moshi.Builder().build()
                .adapter<Map<String, Any>>()
                .toJson(mapOf(
                  "application" to "Vert.x + Kronos ORM",
                  "tableName" to user.__tableName,
                  "columns" to user.__columns.map {
                    mapOf(
                      "name" to it.name,
                      "type" to it.type,
                      "nullable" to it.nullable,
                      "primaryKey" to it.primaryKey.name,
                      "comment" to it.kDoc
                    )
                  }
                ))
          )
      }
      .listen(8888).onComplete { http ->
        if (http.succeeded()) {
          startPromise.complete()
          println("HTTP server started on port 8888")
        } else {
          startPromise.fail(http.cause());
        }
      }
  }

  override fun stop() {
    ds.close()
  }
}
