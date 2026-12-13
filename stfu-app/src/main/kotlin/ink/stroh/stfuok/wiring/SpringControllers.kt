package ink.stroh.stfuok.wiring

import org.springframework.beans.factory.BeanFactory

/** The FXML controller factory (spec/04): controllers are prototype beans, so every loaded view gets a new one. */
class SpringControllers(private val beans: BeanFactory) : (Class<*>) -> Any {
    override fun invoke(type: Class<*>): Any = beans.getBean(type)
}
