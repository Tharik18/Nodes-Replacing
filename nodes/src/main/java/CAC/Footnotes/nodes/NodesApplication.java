package CAC.Footnotes.nodes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"controller","Service"})
public class NodesApplication {

	public static void main(String[] args) {
		SpringApplication.run(NodesApplication.class, args);
	}

}
