package org.example;

import org.example.model.Observation;
import org.example.model.ObservationList;
import org.example.service.XmlFileReader;
import org.example.service.XmlUrlReader;
import org.example.service.XmlValidator;

import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

public class Main {
    //Dane w głównym katalogu projektu:
    final static String[] schemaFiles = { "schema1.xsd", "schema2.xsd" };
    final static String dataObservationFile = "observation.xml";
    final static String dataObservationsFile = "observations.xml";
    //Dane dostępne przez API
    final static String url = "https://nowicki.house/java2/labs/observations.xml";

    public static void main(String[] args) {

        //Sprawdznie zgodności ze schematem
        boolean reslut_1 = XmlValidator.validate(dataObservationFile, schemaFiles);
        boolean reslut_list = XmlValidator.validate(dataObservationsFile, schemaFiles);
        System.out.println("Validate: " + dataObservationFile + " -> " + reslut_1);
        System.out.println("Validate: " + dataObservationsFile + " -> " + reslut_list);

        //Przeczytanie pojedynczej wartości
        Observation observation = XmlFileReader.readObservation(dataObservationFile, Observation.class);
        System.out.println(observation);

        //Wczytanie listy wartości
        ObservationList observationList = XmlFileReader.readObservation(dataObservationsFile, ObservationList.class);

        //Przefiltrowanie tych od -1C do +1C
        List<Observation> observationListFiltered = observationList.getObservations().stream()
                .filter(o -> o.getComment() != null)
                .map(o -> {
                    double valueInCelsius = switch (o.getUnit()) {
                        case Celsius -> o.getValue();
                        case Fahrenheit -> (o.getValue() - 32) * 5.0 / 9.0;
                        case Kelvin -> o.getValue() - 273.15;
                    };
                    return new Observation(o.getTimeStamp(), Observation.TemperatureUnit.Celsius, valueInCelsius, o.getComment());
                })
                .filter(o -> o.getValue() > -1 && o.getValue() < 1)
                .sorted(Comparator.comparingDouble(Observation::getValue))
                .toList();

        observationListFiltered.forEach(System.out::println);

        //Pobranie wartości z sieci
        System.out.println(url);
        ObservationList observationListURL = XmlUrlReader.readObservationFromUrl(url, ObservationList.class);

        System.out.println("Pierwsze 5 pomiarów:");
        observationListURL.getObservations().stream().limit(5).forEach(System.out::println);
        System.out.println("...");

        System.out.println("Liczba pomiarów: " + observationListURL.getObservations().size());

        final long numberOfCommented = observationListURL.getObservations().stream().filter(o -> o.getComment() != null).count();
        final long numberOfUncommented = observationListURL.getObservations().stream().filter(o -> o.getComment() == null).count();

        System.out.println(" - z komentarzem: " + numberOfCommented);
        System.out.println(" - bez komentarzem: " + numberOfUncommented);

        //Liczba pomiarów dla każdej jednostki temperatury
        Map<Observation.TemperatureUnit, Long> countByUnit =
                observationListURL.getObservations().stream().collect(Collectors.groupingBy(o -> o.getUnit(), Collectors.counting()));

        countByUnit.forEach((key, value) -> System.out.println(" - " + key + " -> " + value));

        //Średnia temperatura dla każdej jednostki
        final OptionalDouble averageC = observationListURL.getObservations().stream()
                .filter(o -> o.getUnit() == Observation.TemperatureUnit.Celsius)
                .mapToDouble(o -> o.getValue()).average();

        final OptionalDouble averageF = observationListURL.getObservations().stream()
                .filter(o -> o.getUnit() == Observation.TemperatureUnit.Fahrenheit)
                .mapToDouble(o -> o.getValue()).average();

        final OptionalDouble averageK = observationListURL.getObservations().stream()
                .filter(o -> o.getUnit() == Observation.TemperatureUnit.Kelvin)
                .mapToDouble(o -> o.getValue()).average();

        System.out.println("Średnia temperatura dla jednostek");
        System.out.println(" C -> " + averageC.getAsDouble());
        System.out.println(" F -> " + averageF.getAsDouble());
        System.out.println(" K -> " + averageK.getAsDouble());
    }
}
