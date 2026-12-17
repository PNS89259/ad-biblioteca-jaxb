import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.File;

import biblioteca.Biblioteca;
import biblioteca.Estanteria;
import biblioteca.Libro;
import jakarta.xml.bind.*;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;

public class JAXBTest {

    private static final String CONTEXT_PATH = "biblioteca";
    private static final String XML_FILE = "datos/cuencas/mieres.xml";
    private static final Path CARPETA_DATOS = Path.of("datos", "bibliotecas");
    private static final Path CARPETA_SALIDA = Path.of("datos", "salida");

    public static void main(String[] args) {

        // TEST 1
        try {
            Files.createDirectories(CARPETA_SALIDA);
            System.out.println("Carpeta de salida creada o verificada: " + CARPETA_SALIDA);

            List<Path> ficherosXml = buscarXml(CARPETA_DATOS);

            System.out.println("\nFicheros XML encontrados: " + ficherosXml.size());
            for (Path fichero : ficherosXml) {
                // Mostrar la ruta relativa respecto a CARPETA_DATOS
                Path rutaRelativa = CARPETA_DATOS.relativize(fichero);
                System.out.println("  " + rutaRelativa);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        // TEST 2
        try {
            JAXBContext context = JAXBContext.newInstance(CONTEXT_PATH);
            Unmarshaller unmarshaller = context.createUnmarshaller();

            // 2. Configurar la validación contra el esquema biblioteca.xsd (R3)
            SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            Schema schema = schemaFactory.newSchema(new File("src/main/xsd/biblioteca.xsd"));
            unmarshaller.setSchema(schema);

            // 3. Volvemos a obtener la lista dinámica de ficheros XML
            List<Path> ficherosXml = buscarXml(CARPETA_DATOS);

            System.out.println("\n--- Procesando y validando bibliotecas ---");
            for (Path ficheroPath : ficherosXml) {
                File fichero = ficheroPath.toFile();
                Path rutaRelativa = CARPETA_DATOS.relativize(ficheroPath);

                try {
                    // Unmarshal del fichero actual a objetos Java
                    JAXBElement<Biblioteca> jaxbElement = (JAXBElement<Biblioteca>) unmarshaller.unmarshal(fichero);
                    Biblioteca biblioteca = jaxbElement.getValue();

                    System.out.println("\nBiblioteca leída con éxito: " + rutaRelativa);
                    mostrarBiblioteca(biblioteca);

                } catch (JAXBException e) {
                    // Si un fichero no cumple el esquema (como Mieres), avisa con el motivo y SIGUE (R3)
                    String mensajeError = (e.getLinkedException() != null) ? e.getLinkedException().getMessage() : e.getMessage();
                    System.out.println("\nNo se puede leer " + rutaRelativa + ": " + mensajeError);
                }
            }

        } catch (JAXBException | SAXException | IOException e) {
            e.printStackTrace();
        }
    }

    public static List<Path> buscarXml(Path carpetaBase) throws IOException {
        List<Path> xmlsEncontrados = new ArrayList<>();

        Files.walkFileTree(carpetaBase, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (dir.getFileName() != null && dir.getFileName().toString().equals("copias")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                String nombreFichero = file.getFileName().toString();
                if (nombreFichero.endsWith(".xml")) {
                    xmlsEncontrados.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });

        Collections.sort(xmlsEncontrados);
        return xmlsEncontrados;
    }

    private static void mostrarBiblioteca(Biblioteca biblioteca) {
        System.out.println("Nombre: " + biblioteca.getNombre());
        System.out.println("Ciudad: " + biblioteca.getCiudad());
        System.out.println("Fecha de Inventario: " + biblioteca.getFechaInventario());

        for (Estanteria estanteria : biblioteca.getEstanteria()) {
            System.out.println("\n  Estantería ID: " + estanteria.getId() + " | Tema: " + estanteria.getTema());

            for (Libro libro : estanteria.getLibro()) {
                System.out.println("    - Libro: " + libro.getTitulo() +
                        " | Autor: " + libro.getAutor() +
                        " | Año: " + libro.getAnio() +
                        " | Páginas: " + libro.getPaginas() +
                        " | Prestado: " + libro.isPrestado());
            }
        }
    }
}