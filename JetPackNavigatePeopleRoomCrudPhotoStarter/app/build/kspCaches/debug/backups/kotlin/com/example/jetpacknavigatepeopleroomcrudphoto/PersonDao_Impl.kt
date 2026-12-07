package com.example.jetpacknavigatepeopleroomcrudphoto

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class PersonDao_Impl(
  __db: RoomDatabase,
) : PersonDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfPerson: EntityInsertAdapter<Person>

  private val __deleteAdapterOfPerson: EntityDeleteOrUpdateAdapter<Person>

  private val __updateAdapterOfPerson: EntityDeleteOrUpdateAdapter<Person>
  init {
    this.__db = __db
    this.__insertAdapterOfPerson = object : EntityInsertAdapter<Person>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `people` (`id`,`name`,`age`,`photoPath`) VALUES (nullif(?, 0),?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: Person) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.name)
        statement.bindLong(3, entity.age.toLong())
        val _tmpPhotoPath: String? = entity.photoPath
        if (_tmpPhotoPath == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpPhotoPath)
        }
      }
    }
    this.__deleteAdapterOfPerson = object : EntityDeleteOrUpdateAdapter<Person>() {
      protected override fun createQuery(): String = "DELETE FROM `people` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: Person) {
        statement.bindLong(1, entity.id.toLong())
      }
    }
    this.__updateAdapterOfPerson = object : EntityDeleteOrUpdateAdapter<Person>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `people` SET `id` = ?,`name` = ?,`age` = ?,`photoPath` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: Person) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.name)
        statement.bindLong(3, entity.age.toLong())
        val _tmpPhotoPath: String? = entity.photoPath
        if (_tmpPhotoPath == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpPhotoPath)
        }
        statement.bindLong(5, entity.id.toLong())
      }
    }
  }

  public override suspend fun insertAll(people: List<Person>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPerson.insert(_connection, people)
  }

  public override suspend fun insert(person: Person): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPerson.insert(_connection, person)
  }

  public override suspend fun delete(person: Person): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfPerson.handle(_connection, person)
  }

  public override suspend fun update(person: Person): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfPerson.handle(_connection, person)
  }

  public override fun getAll(): Flow<List<Person>> {
    val _sql: String = "SELECT * FROM people ORDER BY id"
    return createFlow(__db, false, arrayOf("people")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAge: Int = getColumnIndexOrThrow(_stmt, "age")
        val _columnIndexOfPhotoPath: Int = getColumnIndexOrThrow(_stmt, "photoPath")
        val _result: MutableList<Person> = mutableListOf()
        while (_stmt.step()) {
          val _item: Person
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAge: Int
          _tmpAge = _stmt.getLong(_columnIndexOfAge).toInt()
          val _tmpPhotoPath: String?
          if (_stmt.isNull(_columnIndexOfPhotoPath)) {
            _tmpPhotoPath = null
          } else {
            _tmpPhotoPath = _stmt.getText(_columnIndexOfPhotoPath)
          }
          _item = Person(_tmpId,_tmpName,_tmpAge,_tmpPhotoPath)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(personId: Int): Person? {
    val _sql: String = "SELECT * FROM people WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, personId.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAge: Int = getColumnIndexOrThrow(_stmt, "age")
        val _columnIndexOfPhotoPath: Int = getColumnIndexOrThrow(_stmt, "photoPath")
        val _result: Person?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAge: Int
          _tmpAge = _stmt.getLong(_columnIndexOfAge).toInt()
          val _tmpPhotoPath: String?
          if (_stmt.isNull(_columnIndexOfPhotoPath)) {
            _tmpPhotoPath = null
          } else {
            _tmpPhotoPath = _stmt.getText(_columnIndexOfPhotoPath)
          }
          _result = Person(_tmpId,_tmpName,_tmpAge,_tmpPhotoPath)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun count(): Int {
    val _sql: String = "SELECT COUNT(*) FROM people"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll() {
    val _sql: String = "DELETE FROM people"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
