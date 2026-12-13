package shoplite.jms;

import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import jakarta.jms.MessageProducer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import java.util.Hashtable;
import javax.naming.Context;
import javax.naming.InitialContext;

/**
 * Lecture 13.6: a stand-in for the warehouse service. It answers every message on the
 * stock.reserve queue with {"status":"RESERVED"}, copying the request's correlation id.
 */
public final class WarehouseResponder {

  private WarehouseResponder() {}

  public static final String CONTEXT_FACTORY = "org.apache.activemq.jndi.ActiveMQInitialContextFactory";

  public static Connection start(String brokerUrl) {
    try {
      Hashtable<String, String> env = new Hashtable<>();
      env.put(Context.INITIAL_CONTEXT_FACTORY, CONTEXT_FACTORY);
      env.put(Context.PROVIDER_URL, brokerUrl);
      ConnectionFactory factory = (ConnectionFactory) new InitialContext(env).lookup("ConnectionFactory");
      Connection connection = factory.createConnection();
      Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
      MessageProducer replies = session.createProducer(null);
      session.createConsumer(session.createQueue("stock.reserve")).setMessageListener(request -> {
        try {
          TextMessage reply = session.createTextMessage("{\"status\":\"RESERVED\"}");
          // copy the request's correlation id, like most real services do
          reply.setJMSCorrelationID(request.getJMSCorrelationID());
          replies.send(request.getJMSReplyTo(), reply);
        } catch (JMSException e) {
          throw new IllegalStateException(e);
        }
      });
      connection.start();
      return connection;
    } catch (Exception e) {
      throw new IllegalStateException("Cannot start the warehouse responder on " + brokerUrl, e);
    }
  }

  public static void stop(Connection connection) {
    try {
      connection.close();
    } catch (JMSException e) {
      throw new IllegalStateException(e);
    }
  }
}
