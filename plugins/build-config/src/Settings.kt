import org.jetbrains.amper.plugins.Configurable

@Configurable
interface Settings {
    val packageName: String

    val name: String get() = "BuildConfig"

    val visibility: Visibility get() = Visibility.Internal

    val fields: List<Field>

    enum class Visibility {
        Public,
        Internal
    }

    @Configurable
    interface Field {
        val name: String
        val value: String
        val type: Type get() = Type.String

        enum class Type {
            String,
            Int,
            Long,
            Float,
            Double,
            Boolean
        }
    }
}
