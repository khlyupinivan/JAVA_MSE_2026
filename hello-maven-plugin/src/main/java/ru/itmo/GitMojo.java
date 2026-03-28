package ru.itmo;

import java.io.File;
import java.io.IOException;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.project.MavenProject;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

@Mojo(name = "git", defaultPhase = LifecyclePhase.PACKAGE)
public class GitMojo extends AbstractMojo {
    @Component
    private MavenProject project;
    
    /**
     * Выполняет goal git: выводит название текущей ветки Git.
     */
    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        File basedir = project.getBasedir();

        try {
            FileRepositoryBuilder builder = new FileRepositoryBuilder();
            Repository repository = builder
                    .findGitDir(basedir)
                    .build();

            String branch = repository.getBranch();
            if (Constants.HEAD.equals(branch)) {
                branch = repository.getFullBranch();
            }

            getLog().info("Current Git branch: " + branch);
        } catch (IOException e) {
            throw new MojoExecutionException("Failed to determine Git branch", e);
        }
    }
}
