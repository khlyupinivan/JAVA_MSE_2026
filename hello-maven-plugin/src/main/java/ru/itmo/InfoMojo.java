package ru.itmo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.project.MavenProject;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

@Mojo(name = "info", defaultPhase = LifecyclePhase.PREPARE_PACKAGE)
public class InfoMojo extends AbstractMojo {

    @Component
    private MavenProject project;

    /**
     * Выполняет goal info: создаёт файл build.info с информацией о сборке.
     */
    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        String artifactId = project.getArtifactId();
        String version = project.getVersion();

        // Значения по умолчанию, если репозиторий не найден
        String branch = "unknown";
        String commit = "unknown";

        // Получаем git-ветку и hash
        try {
            FileRepositoryBuilder builder = new FileRepositoryBuilder();
            Repository repository = builder
                    .findGitDir(project.getBasedir())
                    .build();

            branch = repository.getBranch();
            ObjectId head = repository.resolve(Constants.HEAD);
            if (head != null) {
                commit = head.getName();
            }
        } catch (IOException e) {
            getLog().warn("Failed to read git info: " + e.getMessage());
        }

        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z").format(new Date());

        String javaVersion = System.getProperty("java.version", "unknown");

        // Куда писать build.info
        File outputDir = new File(project.getBuild().getOutputDirectory());
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new MojoExecutionException("Could not create output directory: " + outputDir);
        }

        File buildInfoFile = new File(outputDir, "build.info");

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(buildInfoFile),
                StandardCharsets.UTF_8)) {

            writer.write("artifact=" + artifactId + "\n");
            writer.write("version=" + version + "\n");
            writer.write("git.branch=" + branch + "\n");
            writer.write("git.commit=" + commit + "\n");
            writer.write("build.timestamp=" + timestamp + "\n");
            writer.write("java.version=" + javaVersion + "\n");

            getLog().info("build.info generated at: " + buildInfoFile.getAbsolutePath());
        } catch (IOException e) {
            throw new MojoExecutionException("Error writing build.info", e);
        }
    }
}
