package it.unisa.resolveIt.benchmarks;

import it.unisa.resolveIt.model.entity.Categoria;
import it.unisa.resolveIt.model.entity.Cliente;
import it.unisa.resolveIt.model.entity.Ticket;
import it.unisa.resolveIt.model.enums.Stato;
import it.unisa.resolveIt.model.repository.CategoriaRepository;
import it.unisa.resolveIt.model.repository.TicketRepository;
import it.unisa.resolveIt.ticket.dto.TicketDTO;
import it.unisa.resolveIt.ticket.service.TicketImpl;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.DynamicHalt;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.infra.Blackhole;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Measurement(iterations = 50, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(2)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@DynamicHalt(model = "rocket")
public class TicketServiceBenchmark {
    private static final int TICKET_COUNT = 5_000;
    private static final int ATTACHMENT_SIZE = 256 * 1024;
    private static final String DESCRIPTION = "d".repeat(1_500);

    private TicketImpl ticketService;
    private Cliente cliente;
    private Categoria categoria;
    private TicketDTO ticketToAdd;
    private List<Ticket> tickets;
    private Ticket savedTicket;

    @Setup(Level.Trial)
    public void setUp() {
        cliente = new Cliente("Ada", "Lovelace", "ada@example.test", "encoded");
        categoria = new Categoria("Benchmark", true);
        categoria.setID_C(1);

        MultipartFile attachment = new InMemoryMultipartFile(
                "file", "benchmark.jpg", "image/jpeg", new byte[ATTACHMENT_SIZE]);
        ticketToAdd = new TicketDTO();
        ticketToAdd.setTitolo("Benchmark ticket");
        ticketToAdd.setDescrizione(DESCRIPTION);
        ticketToAdd.setIdCategoria(categoria.getID_C());
        ticketToAdd.setFileAllegato(attachment);

        LocalDateTime created = LocalDateTime.of(2025, 1, 1, 0, 0);
        tickets = new ArrayList<>(TICKET_COUNT);
        for (int i = 0; i < TICKET_COUNT; i++) {
            Ticket ticket = new Ticket();
            ticket.setID_T((long) i);
            ticket.setTitolo("Ticket " + i);
            ticket.setDescrizione(DESCRIPTION);
            ticket.setCategoria(categoria);
            ticket.setCliente(cliente);
            ticket.setStato(Stato.APERTO);
            ticket.setDataCreazione(created);
            tickets.add(ticket);
        }

        TicketRepository ticketRepository = repositoryProxy(TicketRepository.class,
                (proxy, method, args) -> switch (method.getName()) {
                    case "findByClienteOrderByDataCreazioneDesc" -> tickets;
                    case "save" -> {
                        savedTicket = (Ticket) args[0];
                        yield savedTicket;
                    }
                    default -> defaultValue(proxy, method, args);
                });
        CategoriaRepository categoriaRepository = repositoryProxy(CategoriaRepository.class,
                (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.of(categoria);
                    default -> defaultValue(proxy, method, args);
                });

        ticketService = new TicketImpl();
        inject(ticketService, "ticketRepository", ticketRepository);
        inject(ticketService, "categoriaRepository", categoriaRepository);
    }

    @Benchmark
    public void addTicket(Blackhole blackhole) throws IOException {
        savedTicket = null;
        ticketService.addTicket(ticketToAdd, cliente);
        blackhole.consume(savedTicket);
    }

    @Benchmark
    public List<TicketDTO> getTicketUtente() {
        return ticketService.getTicketUtente(cliente);
    }

    private static <T> T repositoryProxy(Class<T> repositoryType, InvocationHandler handler) {
        Object proxy = Proxy.newProxyInstance(
                repositoryType.getClassLoader(), new Class<?>[]{repositoryType}, handler);
        return repositoryType.cast(proxy);
    }

    private static Object defaultValue(Object proxy, Method method, Object[] args) {
        if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
                case "toString" -> "In-memory " + proxy.getClass().getInterfaces()[0].getSimpleName();
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> null;
            };
        }
        Class<?> type = method.getReturnType();
        if (!type.isPrimitive() || type == void.class) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == char.class) {
            return '\0';
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0.0f;
        }
        return 0.0d;
    }

    private static void inject(Object target, String fieldName, Object dependency) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, dependency);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot inject benchmark dependency: " + fieldName, e);
        }
    }

    private static final class InMemoryMultipartFile implements MultipartFile {
        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] content;

        private InMemoryMultipartFile(String name, String originalFilename, String contentType, byte[] content) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.content = content;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return content.length == 0;
        }

        @Override
        public long getSize() {
            return content.length;
        }

        @Override
        public byte[] getBytes() {
            return content;
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(content);
        }

        @Override
        public void transferTo(File dest) throws IOException {
            Files.write(dest.toPath(), content);
        }
    }
}
