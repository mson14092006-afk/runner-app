package vn.stride

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Entity
data class Run(@PrimaryKey val id:String, val started:Long, val day:String,
               val ms:Long, val meters:Double, val xp:Int=0, val record:Boolean=false,
               val grew:Boolean=false)

@Entity
data class Route(@PrimaryKey val id:String, val path:String)

@Dao
abstract class Runs {
    @Query("SELECT * FROM Run ORDER BY started DESC")
    abstract fun history():Flow<List<Run>>
    @Query("SELECT * FROM Run ORDER BY started DESC LIMIT 1")
    abstract suspend fun latest():Run?
    @Query("SELECT * FROM Run WHERE id=:id")
    abstract suspend fun find(id:String):Run?
    @Query("SELECT path FROM Route WHERE id=:id")
    abstract suspend fun path(id:String):String?
    @Query("SELECT COUNT(*) FROM Run WHERE day=:day AND ms>=:minimum")
    abstract suspend fun qualified(day:String,minimum:Long):Int
    @Query("SELECT COALESCE(SUM(xp),0) FROM Run")
    abstract suspend fun totalXp():Long
    @Query("SELECT MAX(meters) FROM Run")
    abstract suspend fun best():Double?
    @Insert abstract suspend fun insert(run:Run)
    @Insert abstract suspend fun insertPath(route:Route)

    @Transaction
    open suspend fun finish(run:Run, path:String):Run {
        find(run.id)?.let { return it }
        val first = qualified(run.day,QUALIFY)==0
        val result = run.copy(xp=reward(run.ms,run.meters,first),
            record=run.meters > (best() ?: 0.0), grew=first && run.ms>=QUALIFY)
        insert(result)
        insertPath(Route(run.id,path))
        return result
    }
}

@Database(entities=[Run::class,Route::class],version=1,exportSchema=false)
abstract class Store:RoomDatabase() {
    abstract fun runs():Runs
    companion object {
        private val stores=mutableMapOf<String,Store>()
        @Synchronized fun open(context:Context):Runs {
            val email=context.owner() ?: "guest"
            val file=if(email=="guest") "stride.db" else java.util.UUID.nameUUIDFromBytes(email.toByteArray()).toString()+".db"
            val instance=stores[file] ?: Room.databaseBuilder(context.applicationContext,Store::class.java,file).build()
            stores[file]=instance
            return instance.runs()
        }
    }
}

fun List<Run>.days() = filter { it.ms>=QUALIFY }.map { LocalDate.parse(it.day) }.toSet()
